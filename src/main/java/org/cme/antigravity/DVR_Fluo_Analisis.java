/*
 * DVR Fluo Analisis
 *
 * PROCEDENCIA DE ESTE ARCHIVO: el codigo fuente original se perdio, y se
 * recupero descompilando el propio .jar del complemento. Desde entonces se
 * mantiene a mano: las correcciones y los comentarios que siguen se
 * escribieron sobre ese codigo recuperado, no salieron del descompilador.
 *
 * Por eso algunos nombres de variable son los que eligio la herramienta
 * (folderFile, opt, dup) en lugar de los originales. Se dejan como estan
 * para no tocar codigo que funciona y esta verificado contra el binario
 * que se distribuye.
 */
package org.cme.antigravity;

import ij.IJ;
import ij.ImagePlus;
import ij.Prefs;
import ij.WindowManager;
import ij.gui.GenericDialog;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.io.DirectoryChooser;
import ij.measure.Calibration;
import ij.measure.ResultsTable;
import ij.plugin.PlugIn;
import ij.plugin.filter.Analyzer;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.measure.Measurements;
import ij.process.AutoThresholder;
import ij.process.ImageStatistics;
import ij.process.ByteProcessor;
import ij.process.ImageProcessor;
import ij.process.ShortProcessor;
import ij.text.TextPanel;
import ij.text.TextWindow;
import java.awt.Button;
import java.awt.Checkbox;
import java.awt.Choice;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Label;
import java.awt.LayoutManager;
import java.awt.Panel;
import java.awt.Rectangle;
import java.awt.TextArea;
import java.awt.TextField;
import java.awt.Window;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class DVR_Fluo_Analisis
implements PlugIn {
    // Las guias se abren con la ruta "blob" del repositorio, no con "raw":
    // con "raw" el navegador fuerza la descarga del PDF, con "blob" GitHub lo
    // muestra en su visor y el usuario lo lee ahi mismo.
    //
    // Estos enlaces viven dentro del binario, de modo que el complemento ya
    // instalado depende de que la ruta siga existiendo. Si alguna vez se mueve
    // el repositorio, hay que cambiarlos aca y publicar una version nueva: no
    // alcanza con mover los archivos.
    private static final String URL_GUIA = "https://github.com/ezegrondona/DVR-Fluo-Analisis/blob/main/docs/Gu%C3%ADa%20de%20Uso%20-%20DVR%20Fluo%20An%C3%A1lisis.pdf";
    private static final String URL_CALIBRACION = "https://github.com/ezegrondona/DVR-Fluo-Analisis/blob/main/docs/Gu%C3%ADa%20de%20Calibraci%C3%B3n%20FIJI-ImajeJ.pdf";
    // Las guias viajan DENTRO del .jar, de modo que se abren sin internet.
    // Las URL de arriba quedan como reserva, por si el equipo no sabe abrir
    // un PDF.
    private static final String GUIA_RECURSO = "/guias/Guía de Uso - DVR Fluo Análisis.pdf";
    private static final String GUIA_NOMBRE = "Guia de Uso - DVR Fluo Analisis.pdf";
    private static final String CALIBRACION_RECURSO = "/guias/Guía de Calibración FIJI-ImajeJ.pdf";
    private static final String CALIBRACION_NOMBRE = "Guia de Calibracion FIJI-ImageJ.pdf";

    private boolean ir_a_calibrar = false;

    // --- Estetica de los dialogos ------------------------------------------
    // Estas constantes y los tres metodos de interfaz que siguen
    // (estilizarDialogo, mostrarInfoPlugin y abrirLink) vivian en una clase
    // aparte, pensada para compartirse entre complementos. Ahora cada
    // complemento lleva las suyas y no depende de nadie.
    //
    // El motivo es concreto: dos .jar instalados en el mismo Fiji comparten
    // el classpath. Si los dos traen una clase con el mismo nombre y el mismo
    // paquete, la maquina virtual carga una sola -la primera que encuentra- y
    // el otro complemento corre con codigo ajeno, sin aviso y sin error. Con
    // todo adentro de un unico archivo por complemento eso no puede pasar.
    private static final Font FONT_SECCION = new Font("SansSerif", Font.BOLD, 13);
    private static final Font FONT_MENSAJE = new Font("SansSerif", Font.PLAIN, 12);
    private static final Font FONT_BOTON = new Font("SansSerif", Font.PLAIN, 10);
    private static final Font FONT_BOTON_BOLD = new Font("SansSerif", Font.BOLD, 10);
    private static final Color COLOR_CABECERA = new Color(25, 136, 255);
    private static final Color COLOR_TEXTO_SECCION = new Color(255, 255, 255);
    private static final Color COLOR_BOTON_INFO = new Color(0, 151, 161);
    private static final Color COLOR_BOTON_GRIS = new Color(157, 167, 159);
    private static final Color COLOR_BOTON_TEXTO = new Color(255, 255, 255);
    private static final Color COLOR_FONDO_GRIS = new Color(240, 245, 240);
    private static final Color COLOR_BLANCO = Color.WHITE;

    public void run(String arg) {
        block11: {
            while (true) {
                Opciones opt;
                if ((opt = this.mostrarVentanaConfiguracion()) == null) {
                    IJ.showMessage("Proceso finalizado", "PROCESO DETENIDO");
                    break block11;
                }
                if (this.ir_a_calibrar) {
                    GenericDialog gd = new GenericDialog("Calibrar imagen");
                    gd.addMessage("1. Abra una imagen y calibre desde SET SCALE.\n2. Cierre la imagen sin guardar (DON'T SAVE).\n3. Presione OK para continuar.");
                    estilizarDialogo(gd, false);
                    gd.setModal(false);
                    gd.showDialog();
                    while (!gd.wasOKed() && !gd.wasCanceled()) {
                        IJ.wait(100);
                    }
                    if (!gd.wasCanceled()) continue;
                    IJ.showMessage("Proceso finalizado", "PROCESO DETENIDO");
                    break block11;
                }
                DirectoryChooser dc = new DirectoryChooser("Selecciona la carpeta con las fotos a analizar");
                String baseDir = dc.getDirectory();
                if (baseDir == null) {
                    IJ.showMessage("Proceso finalizado", "PROCESO DETENIDO");
                    break block11;
                }
                File folderFile = new File(baseDir);
                LinkedHashMap<String, RowData> dataMap = new LinkedHashMap<String, RowData>();
                IJ.run("Set Measurements...", "area mean display redirect=None decimal=3");
                // CORRECCIÓN: limpiar tablas de análisis previos para evitar acumulación entre carpetas
                ResultsTable rt0 = ResultsTable.getResultsTable();
                if (rt0 != null) rt0.reset();
                DVR_Fluo_Analisis.cerrarVentanaTexto("Summary");

                // Antes de automatizar nada, el usuario ve la primera foto de
                // DAPI con los nucleos que se van a contar y confirma que la
                // seleccion es la que busca, o la corrige. Los mismos valores
                // se aplican despues a todas las fotos.
                ParametrosDapi parametrosDapi = null;
                if (opt.dapi) {
                    parametrosDapi = this.confirmarSeleccionDapi(folderFile);
                    if (parametrosDapi == null) {
                        IJ.showMessage("Proceso finalizado", "PROCESO DETENIDO");
                        break block11;
                    }
                }
                int dapiCount = 0;
                int rojoCount = 0;
                int verdeCount = 0;
                // Los nucleos que segmenta DAPI, guardados por carpeta para
                // volver a medirlos en los canales de color. En nulo cuando
                // no se cuenta: asi el camino de siempre no cambia en nada.
                Map<String, Nucleos> nucleos = opt.contarNucleos
                        ? new LinkedHashMap<String, Nucleos>() : null;
                if (opt.dapi) {
                    dapiCount = this.procesarDapi(folderFile, dataMap, nucleos, parametrosDapi);
                }
                if (opt.verde) {
                    verdeCount = this.procesarCanal(folderFile, dataMap, "af488", opt.tipoArea, "Green", opt.fondoAutomatico, nucleos);
                }
                if (opt.rojo) {
                    rojoCount = this.procesarCanal(folderFile, dataMap, "af594", opt.tipoArea, "Red", opt.fondoAutomatico, nucleos);
                }
                // El umbral se decide DESPUES de medir toda la tanda: con una
                // sola imagen no hay distribucion que mirar.
                if (opt.contarNucleos) {
                    if (opt.verde) this.decidirPositivos(dataMap, false, "AF488 (verde)");
                    if (opt.rojo) this.decidirPositivos(dataMap, true, "AF594 (rojo)");
                }
                // Los parametros de DAPI solo se anotan si hubo fotos de DAPI
                // procesadas: si no, no hay nada a lo que se hayan aplicado.
                this.guardarExcel(folderFile, dataMap, opt, dapiCount > 0 ? parametrosDapi : null);
                StringBuilder msg = new StringBuilder("Proceso Finalizado en:\n" + baseDir + "\n");
                if (opt.dapi) {
                    msg.append("DAPI: ").append(dapiCount).append(" procesadas\n");
                }
                if (opt.verde) {
                    msg.append("AF488: ").append(verdeCount).append(" procesadas\n");
                }
                if (opt.rojo) {
                    msg.append("AF594: ").append(rojoCount).append(" procesadas\n");
                }
                IJ.showMessage("Exito", msg.toString());

                // Cerrar ventanas de resultados y resumen al finalizar
                for (String winTitle : new String[]{"Summary", "Results"}) {
                    DVR_Fluo_Analisis.cerrarVentanaTexto(winTitle);
                }
                GenericDialog gdFinal = new GenericDialog("Analizar otra carpeta");
                gdFinal.addMessage("Presiona OK para seleccionar otra carpeta o Cancelar para salir.");
                estilizarDialogo(gdFinal, false);
                gdFinal.showDialog();
                if (gdFinal.wasCanceled()) break;
            }
            // Salida normal: el usuario cancelo "Analizar otra carpeta" porque termino de
            // trabajar. No se muestra "PROCESO DETENIDO" aca a proposito: ese cartel es
            // para interrupciones, y todas ellas salen por "break block11", que saltea
            // este punto. Llegar hasta aca significa que el trabajo se completo bien.
        }
    }

    /**
     * Cierra una ventana de texto de ImageJ ("Results", "Summary") como corresponde.
     *
     * IMPORTANTE: hay que usar TextWindow.close(), NO dispose(). close() es lo unico
     * que llama a WindowManager.removeWindow() y, en el caso de "Results", a
     * IJ.setTextPanel(null). Con dispose() la ventana destruida sigue registrada:
     *
     *  - "Results": IJ conserva la referencia estatica al TextPanel muerto, asi que
     *    IJ.getTextPanel() nunca vuelve a crear la ventana y ninguna medicion
     *    posterior se muestra (ni la del plugin, ni un Measure manual) hasta
     *    reiniciar Fiji.
     *  - "Summary": tanto este plugin (WindowManager.getWindow) como el propio
     *    ParticleAnalyzer (WindowManager.getFrame) la encuentran por titulo y
     *    reutilizan su ResultsTable, leyendo datos de una ventana muerta.
     *
     * close(false) no abre ningun dialogo: para "Results" el parametro saltea
     * Analyzer.resetCounter(), y para "Summary" saveContents() solo pregunta si el
     * titulo contiene "Results".
     */
    private static void cerrarVentanaTexto(String titulo) {
        Window win = WindowManager.getWindow(titulo);
        if (win instanceof TextWindow) {
            if ("Results".equals(titulo)) {
                // Evita que quede un "Save N measurements?" pendiente para mas adelante.
                Analyzer.setUnsavedMeasurements(false);
            }
            ((TextWindow)win).close(false);
        } else if (win != null) {
            win.setVisible(false);
            win.dispose();
        }
    }

    private Opciones mostrarVentanaConfiguracion() {
        this.ir_a_calibrar = false;
        GenericDialog gd = new GenericDialog("Analizar INTENSIDAD de Fluorescencia");
        gd.addMessage("INFORMACIÓN");
        Panel panelInfo = new Panel(new GridLayout(1, 2, 5, 0));
        Button btnAcerca = new Button("ACERCA DEL PLUGIN");
        Button btnGuia = new Button("GUÍA DE USO");
        btnAcerca.addActionListener(e -> mostrarInfoPlugin());
        btnGuia.addActionListener(e -> abrirDocumento(GUIA_RECURSO, GUIA_NOMBRE, URL_GUIA));
        panelInfo.add(btnAcerca);
        panelInfo.add(btnGuia);
        gd.addPanel(panelInfo);

        gd.addMessage("CALIBRACIÓN");
        Panel panelCalib = new Panel(new GridLayout(1, 2, 5, 0));
        Button btnGuiaCal = new Button("GUÍA DE CALIBRACIÓN");
        Button btnCalibrar = new Button("CALIBRAR");
        btnGuiaCal.addActionListener(e -> abrirDocumento(CALIBRACION_RECURSO, CALIBRACION_NOMBRE, URL_CALIBRACION));
        btnCalibrar.addActionListener(e -> {
            this.ir_a_calibrar = true;
            try {
                Container parent;
                for (parent = ((Component)e.getSource()).getParent(); parent != null && !(parent instanceof GenericDialog); parent = parent.getParent()) {
                }
                if (parent != null) {
                    ((GenericDialog)parent).dispose();
                }
            }
            catch (Exception exception) {
                // empty catch block
            }
        });
        panelCalib.add(btnGuiaCal);
        panelCalib.add(btnCalibrar);
        gd.addPanel(panelCalib);

        gd.addMessage("DETERMINACIONES A ANALIZAR");
        gd.addCheckbox("DAPI", true);
        gd.addCheckbox("Rojo (AF594)", false);
        gd.addCheckbox("Verde (AF488)", false);

        gd.addMessage("MEDICIÓN DE ÁREA");
        gd.addRadioButtonGroup("", new String[]{"Área de Marca", "Área Total de foto"}, 1, 2, "Área de Marca");

        // El conteo NO es una tercera opcion del grupo de arriba, y a
        // proposito: ese grupo contesta COMO se mide el area, y contar es
        // otra pregunta. Si fueran excluyentes habria que correr el
        // complemento dos veces para sacar intensidad y conteo del mismo
        // material, y el porcentaje necesita las dos cosas igual.
        gd.addMessage("CONTEO DE NÚCLEOS MARCADOS");
        gd.addCheckbox("Contar núcleos marcados", false);

        // El titulo lleva "MEDICIÓN" a proposito: estilizarDialogo reconoce
        // esa palabra y lo pinta como cabecera de seccion, igual que las
        // demas.
        gd.addMessage("MEDICIÓN DEL FONDO");
        gd.addCheckbox("Automática (SMO)", true);

        estilizarDialogo(gd, true);
        gd.showDialog();
        if (gd.wasCanceled()) {
            return null;
        }
        if (this.ir_a_calibrar) {
            return new Opciones(false, false, false, "", true);
        }
        // Se leen en el orden en que se agregaron: las casillas por un lado y
        // el grupo de opciones por otro.
        boolean dapi = gd.getNextBoolean();
        boolean rojo = gd.getNextBoolean();
        boolean verde = gd.getNextBoolean();
        boolean contar = gd.getNextBoolean();
        boolean automatico = gd.getNextBoolean();
        String area = gd.getNextRadioButton();

        // Contar nucleos marcados es contar DENTRO de los nucleos que
        // segmenta DAPI: sin DAPI no hay nucleos donde mirar, y sin un
        // canal de color no hay marca que buscar.
        if (contar && !dapi) {
            IJ.showMessage("Falta DAPI",
                    "Para contar núcleos marcados hace falta DAPI: los núcleos "
                    + "se cuentan\ndentro de los que segmenta ese canal, no "
                    + "umbralizando el color.\n\nMarcá DAPI y volvé a "
                    + "intentarlo.");
            return this.mostrarVentanaConfiguracion();
        }
        if (contar && !rojo && !verde) {
            IJ.showMessage("Falta el canal de la marca",
                    "Para contar núcleos marcados hace falta al menos un canal "
                    + "de color.\n\nMarcá Rojo o Verde y volvé a intentarlo.");
            return this.mostrarVentanaConfiguracion();
        }
        return new Opciones(dapi, rojo, verde, area, automatico, contar);
    }

    private void estilizarDialogo(GenericDialog gd, boolean esPrincipal) {
        gd.setBackground(esPrincipal ? COLOR_FONDO_GRIS : COLOR_BLANCO);
        LayoutManager layout = gd.getLayout();
        for (Component c : gd.getComponents()) {
            if (c instanceof Label) {
                estilizarEtiqueta((Label) c, layout);
            }
            if (c instanceof Button) {
                estilizarBoton((Button) c);
            }
            if (!(c instanceof Panel)) continue;
            Panel p = (Panel) c;
            p.setBackground(esPrincipal ? COLOR_FONDO_GRIS : COLOR_BLANCO);
            estirarAlAncho(p, layout);
            for (Component sub : p.getComponents()) {
                if (sub instanceof Button) estilizarBoton((Button) sub);
            }
        }
    }

    private void estilizarEtiqueta(Label l, LayoutManager layout) {
        String txt = l.getText().toUpperCase();
        // Se prueban las dos escrituras, con tilde y sin ella: los titulos del
        // dialogo llevan tilde, pero dejar solo esa variante deja el estilo a
        // merced de como se escriba manana una seccion nueva.
        boolean esSeccion = txt.contains("INFORMACIÓN") || txt.contains("INFORMACION")
                || txt.contains("DETERMINACIONES")
                || txt.contains("MEDICIÓN") || txt.contains("MEDICION")
                || txt.contains("CALIBRACIÓN") || txt.contains("CALIBRACION")
                || txt.contains("ENTRENAMIENTO") || txt.contains("RESULTADOS")
                || txt.contains("CONTEO")
                || txt.contains("VISTA PREVIA")
                || txt.contains("PARÁMETROS") || txt.contains("PARAMETROS");
        if (!esSeccion) {
            l.setFont(FONT_MENSAJE);
            return;
        }
        l.setFont(FONT_SECCION);
        l.setBackground(COLOR_CABECERA);
        l.setForeground(COLOR_TEXTO_SECCION);
        l.setAlignment(Label.CENTER);
        estirarAlAncho(l, layout);
    }

    // Las cabeceras de seccion y los paneles de botones se estiran de borde a
    // borde del dialogo, con el mismo margen lateral. Sin esto quedan al ancho
    // de su texto y el dialogo se ve desalineado.
    private void estirarAlAncho(Component c, LayoutManager layout) {
        if (!(layout instanceof GridBagLayout)) return;
        GridBagLayout gbl = (GridBagLayout) layout;
        GridBagConstraints gbc = gbl.getConstraints(c);
        if (gbc == null) return;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        if (gbc.insets != null) {
            gbc.insets.left = 10;
            gbc.insets.right = 10;
        } else {
            gbc.insets = new Insets(0, 10, 0, 10);
        }
        gbl.setConstraints(c, gbc);
    }

    // Los botones se reconocen por su etiqueta, no por el orden en que se
    // agregaron: asi agregar o mover un boton no descoloca los colores.
    private void estilizarBoton(Button b) {
        String lbl = b.getLabel().toUpperCase();
        b.setForeground(COLOR_BOTON_TEXTO);
        if (lbl.contains("GUÍA DE USO") || lbl.contains("GUIA DE USO")
                || lbl.contains("ACTUALIZAR")) {
            b.setFont(FONT_BOTON_BOLD);
            b.setBackground(COLOR_BOTON_INFO);
        } else if (lbl.contains("INFO") || lbl.contains("ACERCA")) {
            b.setFont(FONT_BOTON);
            b.setBackground(COLOR_BOTON_INFO);
        } else {
            b.setFont(FONT_BOTON);
            b.setBackground(COLOR_BOTON_GRIS);
        }
    }

    private void mostrarInfoPlugin() {
        GenericDialog gd = new GenericDialog("Informacion del Plugin");
        try {
            java.net.URL url = getClass().getResource("/DVR-Fluo-Analisis-logo.png");
            if (url != null) {
                java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(url);
                if (img != null) {
                    int w = 300;
                    int h = (int) (((double) img.getHeight() / img.getWidth()) * w);
                    java.awt.Image escalada = img.getScaledInstance(w, h, java.awt.Image.SCALE_SMOOTH);
                    gd.addImage(new ImagePlus("Logo", escalada));
                }
            }
        } catch (Exception e) {
            // Ignorar errores de carga de imagen para que el complemento siga funcionando
        }

        String infoTexto = "<html><center><br><h3>Analizar Intensidad de Fluorescencia</h3>"
                + "Analisis de Intensidad de Fluorescencia.<br><br>"
                + "<b>Creado por:</b><br><b>Dr. Ezequiel Grondona</b><br>"
                + "-UNC - INICSA - CONICET-<br>- 2026 -<br><br>"
                + "Lea atentamente la guia de uso antes de utilizar el plugin.<br>"
                + "Consultas y sugerencias:<br>ezequiel.grondona@unc.edu.ar<br></center></html>";
        Panel panel = new Panel();
        javax.swing.JLabel etiqueta = new javax.swing.JLabel(infoTexto);
        panel.add(etiqueta);
        gd.addPanel(panel);

        estilizarDialogo(gd, false);
        gd.showDialog();
    }

    /** Abre un documento que viaja dentro del complemento.
     *
     *  Se vuelca a la carpeta temporal del sistema y se abre con el lector de
     *  PDF del usuario. Si ya estaba volcado y no se puede reescribir -lo
     *  habitual cuando quedo abierto en el lector- se abre el que ya esta.
     *
     *  Si no hay forma de abrirlo localmente, se recurre al enlace publicado.
     */
    private void abrirDocumento(String recurso, String nombreVisible, String urlDeReserva) {
        try {
            java.io.File destino = new java.io.File(System.getProperty("java.io.tmpdir"), nombreVisible);
            try {
                java.io.InputStream origen = getClass().getResourceAsStream(recurso);
                if (origen == null) {
                    throw new IOException("El documento no esta dentro del complemento.");
                }
                try {
                    FileOutputStream salida = new FileOutputStream(destino);
                    try {
                        byte[] trozo = new byte[8192];
                        int leidos;
                        while ((leidos = origen.read(trozo)) != -1) {
                            salida.write(trozo, 0, leidos);
                        }
                    } finally {
                        salida.close();
                    }
                } finally {
                    origen.close();
                }
                destino.deleteOnExit();
            } catch (IOException ex) {
                if (!destino.isFile()) {
                    throw ex;
                }
            }
            Desktop.getDesktop().open(destino);
        } catch (Exception e) {
            abrirLink(urlDeReserva);
        }
    }

    private void abrirLink(String url) {
        try {
            Desktop.getDesktop().browse(new URI(url));
        } catch (Exception e) {
            IJ.showMessage("Error", "No se pudo abrir el enlace:" + System.lineSeparator() + e.getMessage());
        }
    }

    // ====================================================================
    //  Estimacion automatica del fondo - Silver Mountain Operator (SMO)
    //
    //  Metodo de Mauro Silberberg y Hernan E. Grecco:
    //    "Robust and unbiased estimation of the background distribution
    //     for automated quantitative imaging"
    //    Journal of the Optical Society of America A (2023).
    //    doi:10.1364/JOSAA.477468
    //  Implementacion de referencia en Python, con licencia MIT:
    //    https://github.com/maurosilber/SMO
    //  Lo que sigue es una reimplementacion propia del mismo metodo.
    //
    //  La idea: donde no hay estructura, la DIRECCION del gradiente
    //  fluctua al azar, y el promedio local de los gradientes unitarios se
    //  cancela (longitud cercana a 0). Donde hay un objeto, las
    //  direcciones son coherentes y el promedio conserva su longitud
    //  (cercana a 1). Los pixeles de valor bajo son, entonces, fondo; la
    //  mediana de su intensidad es el fondo de esa imagen.
    //
    //  Importa que sea POR IMAGEN: en el material de prueba el fondo varia
    //  entre fotos de un mismo canal hasta el doble, de modo que un unico
    //  valor medido una sola vez no puede representarlas a todas.
    // ====================================================================

    /** Lado de la ventana de promediado, en pixeles.
     *
     *  Tiene que ser menor que las estructuras que se quieren conservar:
     *  una ventana mas grande que los objetos los difumina y termina
     *  tomandolos por fondo. 7 es el valor que usan los autores. */
    private static final int SMO_VENTANA = 7;

    /** Percentil de la distribucion nula que separa fondo de estructura. */
    private static final double SMO_PERCENTIL = 5.0;

    /** El umbral depende solo de la ventana, no de la imagen, asi que se
     *  calcula una vez por sesion. Se comprobo que entre 256x256 y
     *  2056x2464 varia menos de un 0,3%. */
    private static Double umbralSmoCache = null;

    /** Indice reflejado en los bordes, sin repetir el borde mismo. Es el
     *  modo "mirror" de la implementacion de referencia. */
    private static int espejo(int i, int n) {
        if (n == 1) return 0;
        int periodo = 2 * (n - 1);
        i = Math.abs(i) % periodo;
        return (i < n) ? i : periodo - i;
    }

    /** Promedio en una ventana cuadrada, aplicado por filas y despues por
     *  columnas: el resultado es el mismo que en dos dimensiones y cuesta
     *  mucho menos. */
    private static float[] filtroMedia(float[] origen, int w, int h, int lado) {
        int r = lado / 2;
        float[] paso = new float[w * h];
        for (int y = 0; y < h; y++) {
            int fila = y * w;
            for (int x = 0; x < w; x++) {
                double suma = 0;
                for (int k = -r; k <= r; k++) suma += origen[fila + espejo(x + k, w)];
                paso[fila + x] = (float) (suma / lado);
            }
        }
        float[] salida = new float[w * h];
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                double suma = 0;
                for (int k = -r; k <= r; k++) suma += paso[espejo(y + k, h) * w + x];
                salida[y * w + x] = (float) (suma / lado);
            }
        }
        return salida;
    }

    /** Aplica el operador: devuelve, para cada pixel, la longitud del
     *  promedio local de los gradientes unitarios. Valores entre 0 y 1. */
    private static float[] smo(float[] px, int w, int h) {
        int n = w * h;
        float[] gx = new float[n];
        float[] gy = new float[n];

        // Gradiente por diferencias centradas, unilaterales en los bordes.
        for (int y = 0; y < h; y++) {
            int fila = y * w;
            int ym = (y == 0) ? 0 : y - 1;
            int yp = (y == h - 1) ? h - 1 : y + 1;
            int dy = yp - ym;
            for (int x = 0; x < w; x++) {
                int xm = (x == 0) ? 0 : x - 1;
                int xp = (x == w - 1) ? w - 1 : x + 1;
                int dx = xp - xm;
                gx[fila + x] = (dx == 0) ? 0f : (px[fila + xp] - px[fila + xm]) / dx;
                gy[fila + x] = (dy == 0) ? 0f : (px[yp * w + x] - px[ym * w + x]) / dy;
            }
        }

        // Normalizar a longitud 1: se conserva la direccion y se descarta
        // la magnitud. Esto es lo que vuelve al metodo no parametrico.
        for (int i = 0; i < n; i++) {
            double largo = Math.sqrt((double) gx[i] * gx[i] + (double) gy[i] * gy[i]);
            if (largo > 0) {
                gx[i] = (float) (gx[i] / largo);
                gy[i] = (float) (gy[i] / largo);
            }
        }

        float[] px_ = filtroMedia(gx, w, h, SMO_VENTANA);
        float[] py_ = filtroMedia(gy, w, h, SMO_VENTANA);
        float[] salida = new float[n];
        for (int i = 0; i < n; i++) {
            salida[i] = (float) Math.sqrt((double) px_[i] * px_[i] + (double) py_[i] * py_[i]);
        }
        return salida;
    }

    /** Umbral bajo la hipotesis nula: que los pixeles no esten
     *  correlacionados. Se obtiene aplicando el operador a ruido uniforme
     *  y quedandose con el percentil indicado. */
    private static double umbralSmo() {
        if (umbralSmoCache != null) return umbralSmoCache.doubleValue();
        int lado = 512;
        float[] ruido = new float[lado * lado];
        java.util.Random azar = new java.util.Random(42L);
        for (int i = 0; i < ruido.length; i++) ruido[i] = azar.nextFloat();
        float[] s = smo(ruido, lado, lado);
        java.util.Arrays.sort(s);
        int k = (int) Math.round(SMO_PERCENTIL / 100.0 * (s.length - 1));
        umbralSmoCache = Double.valueOf(s[k]);
        return umbralSmoCache.doubleValue();
    }

    /** Fondo de la imagen: mediana de la intensidad de los pixeles que el
     *  operador clasifica como fondo. Devuelve 0 si no encuentra ninguno. */
    private static double fondoAutomatico(ImagePlus imp) {
        ImageProcessor ip = imp.getProcessor();
        int w = ip.getWidth();
        int h = ip.getHeight();
        float[] px = (float[]) ip.convertToFloat().getPixels();

        // Los pixeles saturados no informan sobre el fondo y ademas
        // distorsionan el gradiente: se excluyen, como indican los autores.
        double saturado = Double.MAX_VALUE;
        if (ip instanceof ByteProcessor) saturado = 255.0;
        else if (ip instanceof ShortProcessor) saturado = 65535.0;

        float[] s = smo(px, w, h);
        double umbral = umbralSmo();

        int cuantos = 0;
        for (int i = 0; i < s.length; i++) {
            if (s[i] < umbral && px[i] < saturado) cuantos++;
        }
        if (cuantos == 0) return 0.0;

        float[] fondo = new float[cuantos];
        int j = 0;
        for (int i = 0; i < s.length; i++) {
            if (s[i] < umbral && px[i] < saturado) fondo[j++] = px[i];
        }
        java.util.Arrays.sort(fondo);
        int m = fondo.length;
        return (m % 2 == 1) ? fondo[m / 2] : 0.5 * (fondo[m / 2 - 1] + fondo[m / 2]);
    }


    // ====================================================================
    //  SELECCION DE NUCLEOS (DAPI): VISTA PREVIA Y CONFIRMACION
    //
    //  Antes de automatizar nada, el usuario ve la primera foto de DAPI con
    //  los nucleos que el programa va a contar y, si no es lo que busca,
    //  cambia los parametros y vuelve a mirar. Recien cuando la seleccion le
    //  convence se aplica, igual, a todas las fotos.
    //
    //  Hace falta porque lo que sale de DAPI no es un dato que se pueda dar
    //  por bueno sin mirarlo. Depende de tres decisiones: que umbral separa
    //  al nucleo del fondo, desde que tamano algo es un nucleo, y si dos
    //  nucleos que se tocan son uno o son dos. La respuesta correcta cambia
    //  de un material a otro, y con valores fijos nadie se enteraba cuando
    //  fallaban: el conteo salia igual, solo que mal. Y de este conteo
    //  depende el de nucleos marcados, que se mide dentro de estos mismos
    //  objetos.
    //
    //  Lo que se previsualiza y lo que se aplica salen de las MISMAS dos
    //  funciones (prepararMascara y particulas), no de dos copias del mismo
    //  codigo: lo que el usuario confirma es lo que despues se ejecuta.
    // ====================================================================

    /** Los ultimos valores que el usuario confirmo en esta sesion de Fiji.
     *  Son el punto de partida cuando analiza otra carpeta, para no tener que
     *  escribirlos de nuevo. La primera vez se parte de los de siempre. */
    private static ParametrosDapi ultimosParametrosDapi = null;

    /** Con que parametros se separan los nucleos de DAPI del resto. */
    static final class ParametrosDapi {
        /** Metodo de umbral automatico de ImageJ, sin el " dark". */
        final String metodo;
        /** Tamano minimo y maximo de un nucleo, en las unidades de la imagen
         *  elevadas al cuadrado: micras cuadradas si esta calibrada en micras,
         *  pixeles cuadrados si no lo esta. Es lo que hace Analyze Particles
         *  cuando no se le pide "pixel", y lo que el complemento hizo siempre.
         *  (La guia habla de "10 pixeles": solo es cierto sin calibrar.) */
        final double tamMin;
        final double tamMax;
        /** Partir los nucleos que se tocan (Process > Binary > Watershed). */
        final boolean watershed;
        // Solo informativos, para dejarlos anotados en la planilla. No cuentan
        // al decidir si dos juegos de parametros son el mismo.
        String unidad = "";
        String foto = "";

        ParametrosDapi(String metodo, double tamMin, double tamMax, boolean watershed) {
            this.metodo = metodo;
            this.tamMin = tamMin;
            this.tamMax = tamMax;
            this.watershed = watershed;
        }

        /** Lo que el complemento hacia antes de que hubiera nada que elegir. */
        static ParametrosDapi porDefecto() {
            return new ParametrosDapi("Triangle", 10.0, Double.POSITIVE_INFINITY, false);
        }

        /** El tramo "size=..." de las opciones de Analyze Particles. */
        String opcionesTamano() {
            return "size=" + numeroPlano(this.tamMin) + "-"
                    + (Double.isInfinite(this.tamMax) ? "Infinity" : numeroPlano(this.tamMax));
        }

        @Override
        public boolean equals(Object otro) {
            if (!(otro instanceof ParametrosDapi)) return false;
            ParametrosDapi p = (ParametrosDapi) otro;
            return this.metodo.equals(p.metodo)
                    && Double.compare(this.tamMin, p.tamMin) == 0
                    && Double.compare(this.tamMax, p.tamMax) == 0
                    && this.watershed == p.watershed;
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(new Object[]{this.metodo, Double.valueOf(this.tamMin),
                    Double.valueOf(this.tamMax), Boolean.valueOf(this.watershed)});
        }
    }

    /** Un numero escrito sin notacion cientifica, que es la unica forma en
     *  que las opciones de ImageJ lo entienden: "1.0E-4-Infinity" se parte en
     *  el guion del exponente y deja de ser un rango. */
    static String numeroPlano(double x) {
        java.math.BigDecimal b = new java.math.BigDecimal(Double.toString(x)).stripTrailingZeros();
        if (b.scale() < 0) b = b.setScale(0);
        return b.toPlainString();
    }

    /** Lo que el usuario escribio en el cuadro, tal cual, con sus errores. */
    private static final class Entrada {
        final String metodo;
        final String min;
        final String max;
        final boolean watershed;

        Entrada(String metodo, String min, String max, boolean watershed) {
            this.metodo = metodo;
            this.min = min;
            this.max = max;
            this.watershed = watershed;
        }

        static Entrada de(ParametrosDapi p) {
            return new Entrada(p.metodo, numeroPlano(p.tamMin),
                    Double.isInfinite(p.tamMax) ? "Infinity" : numeroPlano(p.tamMax),
                    p.watershed);
        }
    }

    /** Un numero escrito a mano: acepta coma o punto decimal y "Infinity".
     *  Devuelve NaN si no es un numero. */
    private static double numeroEscrito(String texto) {
        String t = texto.trim().replace(',', '.');
        if (t.equalsIgnoreCase("infinity") || t.equalsIgnoreCase("inf") || t.equals("∞")) {
            return Double.POSITIVE_INFINITY;
        }
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    /** Convierte lo escrito en parametros, o dice por que no se puede. */
    static ParametrosDapi interpretarParametros(String metodo, String min, String max,
                                                boolean watershed) {
        double mn = numeroEscrito(min);
        if (Double.isNaN(mn) || Double.isInfinite(mn) || mn < 0) {
            throw new IllegalArgumentException(
                    "El tamaño mínimo tiene que ser un número mayor o igual que 0.");
        }
        // Un maximo vacio es lo mismo que "sin tope".
        double mx = max.trim().isEmpty() ? Double.POSITIVE_INFINITY : numeroEscrito(max);
        if (Double.isNaN(mx) || mx <= 0) {
            throw new IllegalArgumentException(
                    "El tamaño máximo tiene que ser un número mayor que 0, o «Infinity» si no hay tope.");
        }
        if (mx < mn) {
            throw new IllegalArgumentException(
                    "El tamaño máximo no puede ser menor que el mínimo.");
        }
        return new ParametrosDapi(metodo, mn, mx, watershed);
    }

    /** Las fotos de DAPI de la carpeta, en el orden en que se muestran.
     *  Sigue la misma estructura que el lote (una carpeta por campo, o las
     *  fotos sueltas), pero ordenada: "la primera" tiene que ser siempre la
     *  misma, y File.listFiles() no garantiza ningun orden. */
    static List<File> fotosDapi(File folderFile) {
        List<File> lista = new ArrayList<File>();
        File[] subfolders = folderFile.listFiles(File::isDirectory);
        if (subfolders == null || subfolders.length == 0) {
            subfolders = new File[]{folderFile};
        }
        Arrays.sort(subfolders);
        for (File sub : subfolders) {
            File[] files = sub.listFiles();
            if (files == null) continue;
            Arrays.sort(files);
            for (File f : files) {
                String name = f.getName().toLowerCase();
                if (name.endsWith(".tif") && name.contains("dapi")) lista.add(f);
            }
        }
        return lista;
    }

    /** Deja la imagen de DAPI convertida en mascara: los nucleos en blanco, el
     *  resto en negro. Devuelve el nivel de umbral que calculo el metodo, sobre
     *  255. Es el primer paso de la seleccion, tanto en la vista previa como en
     *  el lote. */
    static double prepararMascara(ImagePlus imp, ParametrosDapi p) {
        IJ.run(imp, "8-bit", "");
        IJ.setAutoThreshold(imp, p.metodo + " dark");
        double umbral = imp.getProcessor().getMinThreshold();
        Prefs.blackBackground = true;
        IJ.run(imp, "Convert to Mask", "");
        // Dos nucleos que se tocan salen de la mascara como un solo objeto.
        // Watershed los parte por la linea de menor union.
        if (p.watershed) {
            IJ.run(imp, "Watershed", "");
        }
        return umbral;
    }

    /** Las particulas de una mascara, como selecciones. Es el segundo paso de
     *  la seleccion, comun a la vista previa y al lote. */
    private static Roi[] particulas(ImagePlus mascara, ParametrosDapi p, boolean excluirBorde) {
        RoiManager rm = new RoiManager(false);
        ParticleAnalyzer.setRoiManager(rm);
        try {
            IJ.run(mascara, "Analyze Particles...", p.opcionesTamano()
                    + (excluirBorde ? " exclude" : "") + " show=Nothing add");
            return rm.getRoisAsArray();
        } finally {
            ParticleAnalyzer.setRoiManager(null);
            try {
                rm.reset();
                rm.close();
            } catch (Exception ignorado) {
                // Un gestor que no se deja cerrar no es motivo para perder la vista previa.
            }
        }
    }

    /** Lo que sale de segmentar una foto de DAPI. */
    static final class Seleccion {
        /** Los nucleos que se cuentan: los que el lote va a medir. */
        final Roi[] contados;
        /** Los que se descartan por tocar el borde. Se dibujan, para que el
         *  usuario sepa que estan y que no se cuentan. */
        final Roi[] bordes;
        /** Nivel de umbral que calculo el metodo, sobre 255. */
        final double umbral;
        /** Area de cada nucleo que se cuenta, en unidades calibradas, de menor a mayor. */
        final double[] areas;

        Seleccion(Roi[] contados, Roi[] bordes, double umbral, double[] areas) {
            this.contados = contados;
            this.bordes = bordes;
            this.umbral = umbral;
            this.areas = areas;
        }
    }

    private static String claveDe(Roi r) {
        Rectangle b = r.getBounds();
        return b.x + "," + b.y + "," + b.width + "," + b.height;
    }

    /** Segmenta una foto de DAPI. El original no se toca: se trabaja sobre una copia. */
    static Seleccion seleccionarNucleos(ImagePlus original, ParametrosDapi p) {
        ImagePlus mascara = original.duplicate();
        double umbral = prepararMascara(mascara, p);
        Roi[] contados = particulas(mascara, p, true);
        Roi[] todos = particulas(mascara, p, false);

        // Los que tocan el borde son los que aparecen sin "exclude" y no con
        // el. Se reconocen por su caja: dos particulas distintas no pueden
        // tener la misma.
        HashSet<String> contadosPorClave = new HashSet<String>();
        for (Roi r : contados) contadosPorClave.add(claveDe(r));
        List<Roi> bordes = new ArrayList<Roi>();
        for (Roi r : todos) {
            if (!contadosPorClave.contains(claveDe(r))) bordes.add(r);
        }

        // El area se mide casi como la mide Analyze Particles: solo los pixeles
        // de la mascara, sin los huecos de adentro del contorno. "Casi" porque
        // Analyze Particles tampoco suma los restos sueltos que haya DENTRO de
        // un hueco, y esto si: en un objeto con huecos la diferencia es de
        // menos de 0,02 % (46 px sobre 293.000 en el peor caso medido).
        // Solo afecta al numero que se muestra; QUE nucleos se cuentan sale
        // de Analyze Particles, igual que en el lote.
        mascara.getProcessor().setThreshold(255, 255, ImageProcessor.NO_LUT_UPDATE);
        double[] areas = new double[contados.length];
        for (int i = 0; i < contados.length; ++i) {
            mascara.setRoi(contados[i]);
            areas[i] = mascara.getStatistics(Measurements.AREA | Measurements.LIMIT).area;
        }
        mascara.deleteRoi();
        Arrays.sort(areas);
        return new Seleccion(contados, bordes.toArray(new Roi[0]), umbral, areas);
    }

    /** En que se expresa un area en esta imagen: micras cuadradas, pixeles
     *  cuadrados, pulgadas cuadradas... */
    static String unidadArea(Calibration cal) {
        if (cal == null || !cal.scaled()) return "píxeles²";
        return cal.getUnit() + "²";
    }

    private static String formatoArea(double a) {
        if (a >= 100) return IJ.d2s(a, 0);
        if (a >= 1) return IJ.d2s(a, 1);
        return IJ.d2s(a, 3);
    }

    /** Dibuja la seleccion sobre la foto: cada nucleo con un contorno de color
     *  distinto, para que se vea donde empieza uno y termina el otro, y en rojo
     *  los que se descartan por tocar el borde. */
    private static void dibujarSeleccion(ImagePlus vista, Seleccion s) {
        Overlay capa = new Overlay();
        Color[] ciclo = {Color.YELLOW, Color.CYAN, Color.MAGENTA, Color.GREEN, Color.ORANGE};
        for (int i = 0; i < s.contados.length; ++i) {
            Roi r = (Roi) s.contados[i].clone();
            r.setStrokeColor(ciclo[i % ciclo.length]);
            capa.add(r);
        }
        for (Roi borde : s.bordes) {
            Roi r = (Roi) borde.clone();
            r.setStrokeColor(Color.RED);
            capa.add(r);
        }
        vista.setOverlay(capa);
        vista.updateAndRepaintWindow();
    }

    /** La foto de DAPI que se le muestra al usuario, con su seleccion encima. */
    private static final class VistaPreviaDapi {
        /** La foto tal como es: de aca sale la seleccion. Nunca se muestra ni se retoca. */
        final ImagePlus pristina;
        final File archivo;
        final int totalFotos;
        /** La que se ve en pantalla: con el contraste realzado SOLO para mirarla. */
        ImagePlus vista = null;
        /** Verdadero si la ultima seleccion pedida no se pudo calcular. */
        boolean fallo = false;

        VistaPreviaDapi(ImagePlus pristina, File archivo, int totalFotos) {
            this.pristina = pristina;
            this.archivo = archivo;
            this.totalFotos = totalFotos;
        }

        /** Calcula la seleccion con estos parametros, la dibuja sobre la foto y
         *  devuelve el texto que la describe. Nunca lanza: si falla, lo dice. */
        String mostrar(ParametrosDapi p) {
            Seleccion s;
            try {
                s = seleccionarNucleos(this.pristina, p);
            } catch (RuntimeException e) {
                this.fallo = true;
                return "No se pudo calcular la selección con estos valores:\n" + e.getMessage();
            }
            this.fallo = false;
            this.asegurarVentana();
            dibujarSeleccion(this.vista, s);
            return this.describir(p, s);
        }

        /** Si el usuario cerro la foto, se vuelve a abrir. */
        private void asegurarVentana() {
            if (this.vista != null && this.vista.getWindow() != null) return;
            this.vista = this.pristina.duplicate();
            this.vista.setTitle("Vista previa DAPI - " + this.archivo.getParentFile().getName());
            // Solo cambia el rango de visualizacion: los datos no se tocan, y la
            // seleccion se calcula siempre sobre la foto sin realzar.
            IJ.run(this.vista, "Enhance Contrast", "saturated=0.35");
            this.vista.show();
        }

        private String describir(ParametrosDapi p, Seleccion s) {
            Calibration cal = this.pristina.getCalibration();
            StringBuilder t = new StringBuilder();
            t.append("Foto 1 de ").append(this.totalFotos).append(": ")
                    .append(this.archivo.getParentFile().getName()).append(" / ")
                    .append(this.archivo.getName()).append("\n");
            if (cal.scaled()) {
                t.append("Escala: ").append(IJ.d2s(cal.pixelWidth, 4)).append(" ")
                        .append(cal.getUnit()).append(" por píxel\n");
            } else {
                t.append("La foto no está calibrada: los tamaños son en píxeles.\n");
            }
            t.append("\n");
            t.append("Núcleos que se cuentan: ").append(s.contados.length).append("\n");
            t.append("Tocan el borde y no se cuentan (en rojo): ").append(s.bordes.length).append("\n");
            if (s.areas.length > 0) {
                t.append("Tamaño (").append(unidadArea(cal)).append("): mín. ")
                        .append(formatoArea(s.areas[0])).append(", mediana ")
                        .append(formatoArea(s.areas[s.areas.length / 2])).append(", máx. ")
                        .append(formatoArea(s.areas[s.areas.length - 1])).append("\n");
            } else {
                t.append("No hay ningún núcleo para describir.\n");
            }
            if (s.umbral == ImageProcessor.NO_THRESHOLD) {
                t.append("El método ").append(p.metodo).append(" no pudo calcular un umbral en esta foto.");
            } else {
                t.append("Umbral calculado (").append(p.metodo).append("): ")
                        .append(IJ.d2s(s.umbral, 0)).append(" sobre 255");
            }
            return t.toString();
        }

        void cerrar() {
            if (this.vista != null) {
                this.vista.changes = false;
                this.vista.close();
            }
        }
    }

    private static Entrada leerEntrada(GenericDialog gd) {
        Choice metodo = (Choice) gd.getChoices().get(0);
        TextField min = (TextField) gd.getStringFields().get(0);
        TextField max = (TextField) gd.getStringFields().get(1);
        Checkbox watershed = (Checkbox) gd.getCheckboxes().get(0);
        return new Entrada(metodo.getSelectedItem(), min.getText(), max.getText(),
                watershed.getState());
    }

    private static void escribirInforme(GenericDialog gd, String texto) {
        try {
            gd.getTextArea1().setText(texto);
        } catch (RuntimeException ignorado) {
            // El cuadro se pudo cerrar justo ahora; no hay nada que actualizar.
        }
    }

    /** Pone el cuadro al lado de la foto, para que se vean los dos a la vez. */
    private static void ubicarAlLado(GenericDialog gd, ImagePlus vista) {
        try {
            gd.centerDialog(false);
            gd.pack();
            Window ventana = vista.getWindow();
            if (ventana == null) return;
            Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            Dimension d = gd.getSize();
            int x = ventana.getX() + ventana.getWidth() + 10;
            if (x + d.width > pantalla.x + pantalla.width) {
                // No entra a la derecha de la foto. Si corriendo la foto hacia
                // la izquierda entran los dos, se la corre: es la ventana de la
                // vista previa, no la de nadie. Si ni asi entran, el cuadro
                // queda contra el borde de la pantalla y tapa lo menos posible.
                int xFoto = pantalla.x + pantalla.width - d.width - 10 - ventana.getWidth();
                if (xFoto >= pantalla.x) {
                    ventana.setLocation(xFoto, ventana.getY());
                    x = xFoto + ventana.getWidth() + 10;
                } else {
                    x = pantalla.x + pantalla.width - d.width;
                }
            }
            gd.setLocation(Math.max(pantalla.x, x), Math.max(pantalla.y, ventana.getY()));
        } catch (RuntimeException ignorado) {
            // La posicion es un detalle estetico: si no se puede, queda donde cae.
        }
    }

    private GenericDialog crearDialogoSeleccion(String informe, Entrada e, String unidad,
                                                AtomicBoolean pedido) {
        GenericDialog gd = new GenericDialog("Confirmar la selección de núcleos (DAPI)");
        gd.addMessage("VISTA PREVIA DE LA SELECCIÓN");
        // Diez filas: el informe ocupa siete, y cuando se pide una correccion se
        // le suman tres de aviso. Este cuadro no tiene barra de desplazamiento,
        // y lo que no entra se corta sin decir nada.
        gd.addTextAreas(informe, null, 10, 56);

        gd.addMessage("PARÁMETROS DE LA SELECCIÓN");
        String[] metodos = AutoThresholder.getMethods();
        gd.addChoice("Método de umbral:", metodos,
                Arrays.asList(metodos).contains(e.metodo) ? e.metodo : "Triangle");
        gd.addStringField("Tamaño mínimo (" + unidad + "):", e.min, 8);
        gd.addStringField("Tamaño máximo (" + unidad + "):", e.max, 8);
        gd.addCheckbox("Separar núcleos pegados (Watershed)", e.watershed);

        Panel panelActualizar = new Panel(new GridLayout(1, 1));
        Button btnActualizar = new Button("ACTUALIZAR VISTA PREVIA");
        // El boton solo avisa: el calculo lo hace quien espera el cuadro, no el
        // hilo de la interfaz, para que la ventana no se congele mientras tanto.
        btnActualizar.addActionListener(ev -> pedido.set(true));
        panelActualizar.add(btnActualizar);
        gd.addPanel(panelActualizar);

        gd.addMessage("En la foto, cada núcleo lleva un contorno de color. Un solo contorno\n"
                + "alrededor de varios núcleos quiere decir que se cuentan como uno.\n\n"
                + "Cuando la selección sea la que buscás, presioná OK: se aplica igual\n"
                + "a todas las fotos de DAPI.");

        estilizarDialogo(gd, false);
        TextArea area = gd.getTextArea1();
        area.setEditable(false);
        area.setFont(FONT_MENSAJE);
        area.setBackground(COLOR_FONDO_GRIS);
        return gd;
    }

    /**
     * Muestra la primera foto de DAPI con la seleccion de nucleos y deja que
     * el usuario la corrija hasta que sea la que busca.
     *
     * Devuelve los parametros confirmados, o null si cancelo.
     *
     * Lo que se confirma es SIEMPRE lo que se vio: si el usuario cambia un
     * valor y aprieta OK sin actualizar, no se da por bueno. Se actualiza la
     * vista previa con lo que escribio y se le vuelve a pedir que confirme.
     */
    private ParametrosDapi confirmarSeleccionDapi(File folderFile) {
        ParametrosDapi inicial = ultimosParametrosDapi != null
                ? ultimosParametrosDapi : ParametrosDapi.porDefecto();

        List<File> fotos = fotosDapi(folderFile);
        VistaPreviaDapi vp = null;
        for (File f : fotos) {
            ImagePlus abierta = IJ.openImage(f.getAbsolutePath());
            if (abierta != null) {
                vp = new VistaPreviaDapi(abierta, f, fotos.size());
                break;
            }
        }
        if (vp == null) {
            // No hay ninguna foto de DAPI que mostrar. Se sigue como siempre:
            // el lote dira que no encontro nada.
            return inicial;
        }

        String unidad = unidadArea(vp.pristina.getCalibration());
        ParametrosDapi propuestos = inicial;
        Entrada entrada = Entrada.de(inicial);
        ParametrosDapi mostrados = null;   // los de la seleccion que se ve ahora
        String informe = "";
        String aviso = "";
        ParametrosDapi confirmado = null;
        AtomicBoolean pedido = new AtomicBoolean(false);

        try {
            while (true) {
                if (mostrados == null || !mostrados.equals(propuestos)) {
                    informe = vp.mostrar(propuestos);
                    mostrados = vp.fallo ? null : propuestos;
                }

                GenericDialog gd = crearDialogoSeleccion(aviso + informe, entrada, unidad, pedido);
                ubicarAlLado(gd, vp.vista);
                // Sin bloquear: asi se puede hacer zoom y recorrer la foto
                // mientras se decide.
                gd.setModal(false);
                gd.showDialog();
                while (!gd.wasOKed() && !gd.wasCanceled() && gd.isDisplayable()) {
                    if (pedido.getAndSet(false)) {
                        try {
                            Entrada e = leerEntrada(gd);
                            ParametrosDapi nuevos = interpretarParametros(e.metodo, e.min, e.max, e.watershed);
                            String texto = vp.mostrar(nuevos);
                            if (!vp.fallo) {
                                propuestos = nuevos;
                                mostrados = nuevos;
                            }
                            escribirInforme(gd, texto);
                        } catch (IllegalArgumentException ex) {
                            escribirInforme(gd, "No se actualizó: " + ex.getMessage());
                        }
                    }
                    IJ.wait(100);
                }
                if (!gd.wasOKed()) {
                    break;   // cancelo, o cerro el cuadro
                }

                entrada = leerEntrada(gd);
                try {
                    ParametrosDapi leidos = interpretarParametros(entrada.metodo,
                            entrada.min, entrada.max, entrada.watershed);
                    if (leidos.equals(mostrados)) {
                        confirmado = leidos;
                        break;
                    }
                    propuestos = leidos;
                    aviso = "Los valores cambiaron desde la última vista previa. Ya se actualizó:\n"
                            + "revisá la selección y volvé a presionar OK.\n\n";
                } catch (IllegalArgumentException ex) {
                    aviso = ex.getMessage() + "\n\n";
                }
            }
        } finally {
            vp.cerrar();
        }

        if (confirmado != null) {
            confirmado.unidad = unidad;
            confirmado.foto = vp.archivo.getParentFile().getName() + " / " + vp.archivo.getName();
            ultimosParametrosDapi = confirmado;
        }
        return confirmado;
    }

    private int procesarDapi(File folderFile, Map<String, RowData> dataMap,
                             Map<String, Nucleos> nucleos, ParametrosDapi p) {
        int count = 0;
        File[] subfolders = folderFile.listFiles(File::isDirectory);
        if (subfolders == null || subfolders.length == 0) {
            subfolders = new File[]{folderFile};
        }
        for (File sub : subfolders) {
            File[] files = sub.listFiles();
            if (files == null) continue;
            for (File f : files) {
                ImagePlus imp;
                String name = f.getName().toLowerCase();
                if (!name.endsWith(".tif") || !name.contains("dapi") || (imp = IJ.openImage(f.getAbsolutePath())) == null) continue;
                imp.show();
                imp.setTitle(sub.getName() + "_" + f.getName());
                // Umbral y mascara con los parametros que el usuario confirmo en
                // la vista previa. Es la misma funcion que uso ella: lo que se
                // vio es lo que se hace.
                prepararMascara(imp, p);

                // El conteo de nucleos y el recuento de area de siempre salen
                // de la MISMA llamada, con los mismos parametros. Lo unico que
                // se agrega es "add", que deja cada particula como una
                // seleccion: son exactamente los nucleos que se contaron,
                // incluidos los que el "exclude" dejo afuera por tocar el
                // borde. Volver a segmentar aparte daria otros objetos.
                RoiManager rm = null;
                String opciones = p.opcionesTamano() + " show=Outlines exclude summarize";
                if (nucleos != null) {
                    rm = new RoiManager(false);
                    ParticleAnalyzer.setRoiManager(rm);
                    opciones = opciones + " add";
                }
                IJ.run(imp, "Analyze Particles...", opciones);
                if (rm != null) {
                    Roi[] capturados = rm.getRoisAsArray();
                    nucleos.put(sub.getName(), new Nucleos(capturados,
                            imp.getWidth(), imp.getHeight()));
                    ParticleAnalyzer.setRoiManager(null);
                    // Las selecciones y el recuento salen de la misma
                    // llamada, asi que tienen que coincidir. Si no
                    // coincidieran, el porcentaje de marcados se estaria
                    // dividiendo por un total que no es el de los nucleos
                    // que se midieron. Mejor saberlo.
                    RowData control = dataMap.get(sub.getName());
                    if (control != null && control.cantidadCelulas > 0
                            && capturados.length != control.cantidadCelulas) {
                        IJ.log("DVR Fluo: en «" + sub.getName() + "» se contaron "
                                + control.cantidadCelulas + " núcleos pero se "
                                + "recuperaron " + capturados.length
                                + " selecciones. El porcentaje de marcados de esa "
                                + "carpeta puede no cerrar.");
                    }
                    try {
                        rm.reset();
                        rm.close();
                    } catch (Exception ignorado) {
                        // Un gestor de selecciones que no se deja cerrar no es
                        // motivo para perder el analisis.
                    }
                }
                Window sumWin = WindowManager.getWindow("Summary");
                if (sumWin instanceof TextWindow) {
                    TextPanel tp = ((TextWindow)sumWin).getTextPanel();
                    String headingsStr = tp.getColumnHeadings();
                    String[] headings = headingsStr.split("\t");
                    String lastLineStr = tp.getLine(tp.getLineCount() - 1);
                    String[] lastLine = lastLineStr.split("\t");
                    RowData row = dataMap.get(sub.getName());
                    if (row == null) {
                        row = new RowData(sub.getName());
                        dataMap.put(sub.getName(), row);
                    }
                    for (int i = 0; i < Math.min(headings.length, lastLine.length); ++i) {
                        String h = headings[i].trim();
                        if (h.equals("Count")) {
                            row.cantidadCelulas = (int)Double.parseDouble(lastLine[i]);
                            continue;
                        }
                        if (!h.equals("Total Area")) continue;
                        row.areaTotalNucleos = Double.parseDouble(lastLine[i]);
                    }
                }
                ++count;
                imp.changes = false;
                imp.close();
                IJ.run("Close All");
            }
        }
        return count;
    }

    private int procesarCanal(File folderFile, Map<String, RowData> dataMap, String pattern, String tipoArea, String colorName, boolean fondoAuto, Map<String, Nucleos> nucleos) {
        int count = 0;
        Integer backgroundValue = null;
        ResultsTable rt = ResultsTable.getResultsTable();
        if (rt != null) rt.reset();

        File[] subfolders = folderFile.listFiles(File::isDirectory);
        if (subfolders == null || subfolders.length == 0) {
            subfolders = new File[]{folderFile};
        }
        for (File sub : subfolders) {
            File[] files = sub.listFiles();
            if (files == null) continue;
            for (File f : files) {
                ImagePlus imp;
                String name = f.getName().toLowerCase();
                if (!name.endsWith(".tif") || !name.contains(pattern) || (imp = IJ.openImage(f.getAbsolutePath())) == null) continue;
                imp.show();

                // El titulo es lo que identifica a cada fila en la tabla de
                // resultados. Antes eso se conseguia renombrando el archivo en
                // el disco; cambiar el titulo de la imagen ya abierta cumple
                // la misma funcion y no toca el material del usuario.
                imp.setTitle(sub.getName() + "_" + f.getName());

                // La seleccion se sigue calculando sobre un duplicado de 8
                // bits. Los umbrales automaticos de ImageJ estan pensados para
                // esa profundidad, y calcularlos sobre los 16 bits moveria la
                // segmentacion. Lo que cambia en esta version es la escala en
                // que se MIDE, no la forma en que se segmenta.
                Roi roi = null;
                if (tipoArea.equals("\u00c1rea de Marca")) {
                    ImagePlus dup = imp.duplicate();
                    IJ.run(dup, "8-bit", "");
                    String thresh = pattern.contains("488") ? "Moments dark" : "Triangle dark";
                    IJ.setAutoThreshold(dup, thresh);
                    IJ.run(dup, "Create Selection", "");
                    roi = dup.getRoi();
                    dup.close();
                }

                double fondo = 0.0;
                if (fondoAuto) {
                    // Se estima en cada imagen. El fondo no es el mismo en
                    // todas las fotos de un canal: en el material de prueba
                    // llego a variar al doble dentro de la misma tanda.
                    fondo = fondoAutomatico(imp);
                } else if (backgroundValue == null) {
                    if (pattern.contains("594")) {
                        IJ.run(imp, "Red", "");
                    } else if (pattern.contains("488")) {
                        IJ.run(imp, "Green", "");
                    }
                    if (rt != null) {
                        rt.reset();
                        rt.show("Results"); // Forzar visibilidad para feedback de tecla 'm'
                    }
                    double val;
                    while (true) {
                        GenericDialog gd = new GenericDialog("Determinar de Fondo");
                        gd.addMessage("1. Dibuje un rectangulo sobre el FONDO de la imagen.\n2. Presione la tecla 'm' para medir.\n3. Presione OK para capturar el valor.");
                        estilizarDialogo(gd, false);
                        gd.setModal(false);
                        gd.showDialog();
                        while (!gd.wasOKed() && !gd.wasCanceled()) {
                            IJ.wait(100);
                        }
                        if (gd.wasCanceled()) {
                            return 0;
                        }
                        if (rt != null && rt.size() > 0) {
                            val = rt.getValue("Mean", rt.size() - 1);
                            break;
                        }
                        GenericDialog aviso = new GenericDialog("Falta medir el fondo");
                        aviso.addMessage("ADVERTENCIA: No se detect\u00f3 ninguna medici\u00f3n.\nUse \"m\" para medir fondo.");
                        estilizarDialogo(aviso, false);
                        aviso.showDialog();
                        if (aviso.wasCanceled()) {
                            return 0;
                        }
                    }
                    GenericDialog gdConf = new GenericDialog("Confirmar Sustraccion");
                    gdConf.addNumericField("Valor a restar de todas las " + colorName.toUpperCase() + ":", val, 0);
                    estilizarDialogo(gdConf, false);
                    gdConf.showDialog();
                    backgroundValue = Integer.valueOf(gdConf.wasCanceled() ? 0 : (int)gdConf.getNextNumber());
                    if (rt != null) rt.reset(); // Limpiar tabla tras capturar fondo para empezar de cero con las fotos
                    fondo = backgroundValue.doubleValue();
                } else {
                    fondo = backgroundValue.doubleValue();
                }

                // "Subtract" solo afecta a la seleccion activa, de modo que se
                // resta con la seleccion apagada y recien despues se aplica la
                // marca para medir dentro de ella.
                IJ.run(imp, "Select None", "");
                if (fondo > 0.0) {
                    IJ.run(imp, "Subtract...", "value=" + Math.round(fondo));
                }

                // Cada nucleo de DAPI, medido en este canal y con el fondo ya
                // descontado. Va aca, antes de aplicar la marca: la seleccion
                // de marca taparia los nucleos que quedan fuera de ella, que
                // son justamente los negativos.
                if (nucleos != null) {
                    this.medirNucleos(imp, nucleos.get(sub.getName()),
                            dataMap, sub.getName(), pattern, colorName);
                }

                if (roi != null) {
                    imp.setRoi(roi);
                }

                IJ.run(imp, "Measure", "");
                rt = ResultsTable.getResultsTable();
                if (rt != null && rt.size() > 0) {
                    String[] headings;
                    RowData row = dataMap.get(sub.getName());
                    if (row == null) {
                        row = new RowData(sub.getName());
                        dataMap.put(sub.getName(), row);
                    }
                    if (pattern.contains("594")) {
                        row.fondoRojo = fondo;
                    } else {
                        row.fondoVerde = fondo;
                    }
                    for (String h : headings = rt.getHeadings()) {
                        double val;
                        if (h.equals("Mean")) {
                            val = rt.getValue(h, rt.size() - 1);
                            if (pattern.contains("594")) {
                                row.intensidadRojo = val;
                                continue;
                            }
                            row.intensidadVerde = val;
                            continue;
                        }
                        if (!h.equals("Area")) continue;
                        val = rt.getValue(h, rt.size() - 1);
                        if (pattern.contains("594")) {
                            row.areaRojo = val;
                            continue;
                        }
                        row.areaVerde = val;
                    }
                }
                ++count;
                imp.changes = false;
                imp.close();
                IJ.run("Close All");
            }
        }
        return count;
    }

    private void guardarExcel(File folderFile, Map<String, RowData> dataMap, Opciones opt,
                              ParametrosDapi parametrosDapi) {
        if (dataMap.isEmpty()) {
            return;
        }
        try {
            XSSFWorkbook wb = new XSSFWorkbook();
            XSSFSheet sheet = wb.createSheet("Resultados");
            XSSFRow header = sheet.createRow(0);
            ArrayList<String> cols = new ArrayList<String>(Arrays.asList("Carpeta", "Cantidad de c\u00e9lulas", "\u00c1rea de total N\u00facleos"));
            if (opt.verde) {
                cols.add("Intensidad de Marca (AF488)");
                cols.add("\u00c1rea de Marca (AF488)");
                cols.add("Fondo restado (AF488)");
                if (opt.contarNucleos) {
                    cols.add("N\u00facleos marcados (AF488)");
                    cols.add("% de n\u00facleos marcados (AF488)");
                    cols.add("Umbral de positividad (AF488)");
                }
            }
            if (opt.rojo) {
                cols.add("Intensidad de Marca (AF594)");
                cols.add("\u00c1rea de Marca (AF594)");
                cols.add("Fondo restado (AF594)");
                if (opt.contarNucleos) {
                    cols.add("N\u00facleos marcados (AF594)");
                    cols.add("% de n\u00facleos marcados (AF594)");
                    cols.add("Umbral de positividad (AF594)");
                }
            }
            for (int i = 0; i < cols.size(); ++i) {
                header.createCell(i).setCellValue(cols.get(i));
            }
            int rowIndex = 1;
            ArrayList<String> sortedKeys = new ArrayList<String>(dataMap.keySet());
            Collections.sort(sortedKeys);
            for (String key : sortedKeys) {
                RowData data = dataMap.get(key);
                XSSFRow row = sheet.createRow(rowIndex++);
                int cIdx = 0;
                row.createCell(cIdx++).setCellValue(data.carpeta);
                row.createCell(cIdx++).setCellValue(data.cantidadCelulas);
                row.createCell(cIdx++).setCellValue(data.areaTotalNucleos);
                if (opt.verde) {
                    row.createCell(cIdx++).setCellValue(data.intensidadVerde);
                    row.createCell(cIdx++).setCellValue(data.areaVerde);
                    row.createCell(cIdx++).setCellValue(data.fondoVerde);
                    if (opt.contarNucleos) {
                        // Si el conteo no se pudo hacer en esta carpeta, la
                        // celda queda VACIA. Un cero seria un dato: diria que
                        // se contaron y no habia ninguno.
                        if (data.positivosVerde >= 0) {
                            row.createCell(cIdx).setCellValue(data.positivosVerde);
                            row.createCell(cIdx + 1).setCellValue(
                                    data.porcentaje(data.positivosVerde));
                            row.createCell(cIdx + 2).setCellValue(data.umbralVerde);
                        }
                        cIdx += 3;
                    }
                }
                if (!opt.rojo) continue;
                row.createCell(cIdx++).setCellValue(data.intensidadRojo);
                row.createCell(cIdx++).setCellValue(data.areaRojo);
                row.createCell(cIdx++).setCellValue(data.fondoRojo);
                if (opt.contarNucleos) {
                    if (data.positivosRojo >= 0) {
                        row.createCell(cIdx).setCellValue(data.positivosRojo);
                        row.createCell(cIdx + 1).setCellValue(
                                data.porcentaje(data.positivosRojo));
                        row.createCell(cIdx + 2).setCellValue(data.umbralRojo);
                    }
                    cIdx += 3;
                }
            }
            for (int i = 0; i < cols.size(); ++i) {
                sheet.autoSizeColumn(i);
            }

            // Con que se separaron los nucleos. Son valores que el usuario
            // elige y que cambian el resultado, asi que quedan escritos junto
            // a el: sin esto no hay modo de saber despues con que se conto. Va
            // en una hoja aparte para no mover las columnas de "Resultados".
            if (parametrosDapi != null) {
                XSSFSheet hoja = wb.createSheet("Parámetros DAPI");
                String[][] filas = {
                    {"Parámetro", "Valor"},
                    {"Método de umbral", parametrosDapi.metodo},
                    {"Tamaño mínimo de un núcleo (" + parametrosDapi.unidad + ")",
                        numeroPlano(parametrosDapi.tamMin)},
                    {"Tamaño máximo de un núcleo (" + parametrosDapi.unidad + ")",
                        Double.isInfinite(parametrosDapi.tamMax) ? "Sin tope" : numeroPlano(parametrosDapi.tamMax)},
                    {"Separar núcleos pegados (Watershed)", parametrosDapi.watershed ? "Sí" : "No"},
                    {"Núcleos que tocan el borde", "No se cuentan"},
                    {"Foto en la que se confirmó la selección", parametrosDapi.foto}
                };
                for (int i = 0; i < filas.length; ++i) {
                    XSSFRow fila = hoja.createRow(i);
                    fila.createCell(0).setCellValue(filas[i][0]);
                    fila.createCell(1).setCellValue(filas[i][1]);
                }
                hoja.autoSizeColumn(0);
                hoja.autoSizeColumn(1);
            }
            String fileName = "Resultados - " + folderFile.getName() + ".xlsx";
            File outFile = new File(folderFile, fileName);
            try (FileOutputStream fos = new FileOutputStream(outFile);){
                wb.write(fos);
            }
            wb.close();
        }
        catch (IOException e) {
            IJ.error(("Error al guardar Excel: " + e.getMessage()));
        }
    }


    // ======================================================================
    //  CONTEO DE NUCLEOS MARCADOS
    // ----------------------------------------------------------------------
    //  No se umbraliza el canal de color para contar manchas. Se reusan los
    //  nucleos que ya segmento DAPI y se mide cada uno en el canal marcado.
    //
    //  El motivo no es de prolijidad: lo que se quiere es un PORCENTAJE, y un
    //  porcentaje exige que el numerador y el denominador salgan de los
    //  mismos objetos. Umbralizando el color aparte, los nucleos pegados se
    //  fusionan distinto que en DAPI, el descarte de los que tocan el borde
    //  cae en otro lado, y la senal que no es nuclear se cuenta como si lo
    //  fuera. El cociente dejaria de ser un cociente.
    // ======================================================================

    /** Los nucleos de un campo, con el tamanio de la imagen de donde salieron. */
    private static class Nucleos {
        final Roi[] rois;
        final int ancho;
        final int alto;

        Nucleos(Roi[] rois, int ancho, int alto) {
            this.rois = rois;
            this.ancho = ancho;
            this.alto = alto;
        }
    }

    /**
     * Mide la intensidad media de cada nucleo en la imagen de un canal.
     *
     * No decide nada: solo guarda las intensidades. Quien separa marcados de
     * no marcados es decidirPositivos(), despues de ver toda la tanda.
     */
    private void medirNucleos(ImagePlus imp, Nucleos n,
                              Map<String, RowData> dataMap, String carpeta,
                              String pattern, String colorName) {
        if (n == null) {
            IJ.log("DVR Fluo: en «" + carpeta + "» no hay núcleos de DAPI; "
                    + "no se cuenta el canal " + colorName + ".");
            return;
        }
        // Los nucleos son coordenadas de la imagen de DAPI. Si el canal de
        // color no mide lo mismo, esas coordenadas caen en otro lado y lo que
        // se mediria no tendria nada que ver con el nucleo.
        if (n.ancho != imp.getWidth() || n.alto != imp.getHeight()) {
            IJ.log("DVR Fluo: en «" + carpeta + "» el canal " + colorName
                    + " mide " + imp.getWidth() + "x" + imp.getHeight()
                    + " y el DAPI " + n.ancho + "x" + n.alto
                    + ". No se cuenta: los núcleos no caen en el mismo lugar.");
            return;
        }
        double[] medias = new double[n.rois.length];
        for (int k = 0; k < n.rois.length; ++k) {
            imp.setRoi(n.rois[k]);
            ImageStatistics st = imp.getStatistics(Measurements.MEAN);
            medias[k] = st.mean;
        }
        imp.deleteRoi();

        RowData fila = dataMap.get(carpeta);
        if (fila == null) {
            fila = new RowData(carpeta);
            dataMap.put(carpeta, fila);
        }
        if (pattern.contains("594")) {
            fila.mediasRojo = medias;
        } else {
            fila.mediasVerde = medias;
        }
    }

    /**
     * Separa marcados de no marcados, con un umbral para toda la tanda.
     *
     * Un umbral por imagen flotaria de foto en foto y los porcentajes de dos
     * campos del mismo animal dejarian de ser comparables. Uno solo para toda
     * la corrida, confirmado por el usuario y escrito en la planilla, si.
     */
    private void decidirPositivos(Map<String, RowData> dataMap, boolean esRojo,
                                  String etiqueta) {
        java.util.ArrayList<Double> juntas = new java.util.ArrayList<Double>();
        for (RowData r : dataMap.values()) {
            double[] m = esRojo ? r.mediasRojo : r.mediasVerde;
            if (m == null) continue;
            for (double v : m) juntas.add(Double.valueOf(v));
        }
        if (juntas.isEmpty()) {
            IJ.log("DVR Fluo: no se pudo medir ningún núcleo en " + etiqueta
                    + "; no hay conteo para ese canal.");
            return;
        }
        double[] valores = new double[juntas.size()];
        for (int i = 0; i < valores.length; ++i) {
            valores[i] = juntas.get(i).doubleValue();
        }

        double umbral = this.confirmarUmbral(etiqueta, valores);
        if (Double.isNaN(umbral)) {
            IJ.log("DVR Fluo: conteo de " + etiqueta + " cancelado por el "
                    + "usuario; la planilla sale sin esas columnas llenas.");
            return;
        }
        for (RowData r : dataMap.values()) {
            double[] m = esRojo ? r.mediasRojo : r.mediasVerde;
            if (m == null) continue;
            int positivos = 0;
            for (double v : m) {
                if (v >= umbral) ++positivos;
            }
            if (esRojo) {
                r.positivosRojo = positivos;
                r.umbralRojo = umbral;
            } else {
                r.positivosVerde = positivos;
                r.umbralVerde = umbral;
            }
        }
    }

    /**
     * Propone un umbral, lo muestra con los numeros que lo respaldan, y deja
     * que el usuario lo acepte o lo cambie.
     *
     * Lo importante de este cuadro no es la propuesta: es lo que se muestra
     * al lado. Un corte automatico SIEMPRE parte la distribucion en dos,
     * tambien cuando no hay nada marcado, y el programa no tiene forma de
     * darse cuenta solo. Quien puede darse cuenta es el que mira las
     * imagenes, y para eso necesita ver de donde sale el numero.
     */
    private double confirmarUmbral(String etiqueta, double[] valores) {
        double[] orden = valores.clone();
        Arrays.sort(orden);
        double propuesto = umbralOtsu(orden);

        int positivos = 0;
        double sumaAlta = 0.0;
        double sumaBaja = 0.0;
        for (double v : orden) {
            if (v >= propuesto) {
                ++positivos;
                sumaAlta += v;
            } else {
                sumaBaja += v;
            }
        }
        int negativos = orden.length - positivos;
        double mediaAlta = positivos > 0 ? sumaAlta / positivos : 0.0;
        double mediaBaja = negativos > 0 ? sumaBaja / negativos : 0.0;
        double mediana = orden[orden.length / 2];

        GenericDialog gd = new GenericDialog("Umbral de positividad — " + etiqueta);
        gd.addMessage("Se midieron " + orden.length + " núcleos en " + etiqueta
                + ", con el fondo ya descontado:\n"
                + "    mínima " + IJ.d2s(orden[0], 2)
                + "        mediana " + IJ.d2s(mediana, 2)
                + "        máxima " + IJ.d2s(orden[orden.length - 1], 2));
        gd.addMessage("El corte automático queda en " + IJ.d2s(propuesto, 2)
                + " y deja " + positivos + " positivos ("
                + IJ.d2s(100.0 * positivos / orden.length, 1) + " %).\n"
                + "Los que quedan abajo promedian " + IJ.d2s(mediaBaja, 2)
                + " y los de arriba, " + IJ.d2s(mediaAlta, 2) + ".");
        if (positivos == 0 || negativos == 0) {
            gd.addMessage("ATENCIÓN: el corte deja todos los núcleos de un "
                    + "mismo lado.");
        } else if (mediaAlta < 2.0 * mediaBaja) {
            // Dos grupos que promedian casi lo mismo no son dos grupos.
            gd.addMessage("ATENCIÓN: los dos grupos promedian valores "
                    + "parecidos.\nPuede que en esta tanda no haya marca: el "
                    + "corte automático parte\nla distribución en dos de "
                    + "todos modos, y no sabe distinguir ese caso.");
        }
        gd.addNumericField("Umbral de positividad:", propuesto, 2);
        gd.addMessage("Se aplica a toda la tanda y queda escrito en la "
                + "planilla,\npara que el porcentaje se pueda defender "
                + "después.");
        estilizarDialogo(gd, false);
        gd.showDialog();
        if (gd.wasCanceled()) {
            return Double.NaN;
        }
        return gd.getNextNumber();
    }

    /**
     * Otsu sobre una lista de valores: el corte que mejor separa dos grupos.
     *
     * Es el mismo metodo que usa ImageJ sobre el histograma de una imagen,
     * aplicado aca al histograma de las intensidades de los nucleos. Se usan
     * 256 cajones entre el minimo y el maximo, como haria sobre 8 bits.
     */
    private static double umbralOtsu(double[] ordenados) {
        int n = ordenados.length;
        if (n < 2) {
            return ordenados.length == 1 ? ordenados[0] : 0.0;
        }
        double min = ordenados[0];
        double max = ordenados[n - 1];
        if (max <= min) {
            return min;
        }
        int CAJONES = 256;
        int[] h = new int[CAJONES];
        for (double v : ordenados) {
            int b = (int) ((v - min) / (max - min) * (CAJONES - 1));
            ++h[b];
        }
        double sumaTotal = 0.0;
        for (int i = 0; i < CAJONES; ++i) {
            sumaTotal += (double) i * h[i];
        }
        double sumaBaja = 0.0;
        int pesoBajo = 0;
        double mejor = -1.0;
        int corte = 0;
        for (int i = 0; i < CAJONES; ++i) {
            pesoBajo += h[i];
            if (pesoBajo == 0) continue;
            int pesoAlto = n - pesoBajo;
            if (pesoAlto == 0) break;
            sumaBaja += (double) i * h[i];
            double mediaBaja = sumaBaja / pesoBajo;
            double mediaAlta = (sumaTotal - sumaBaja) / pesoAlto;
            double entre = (double) pesoBajo * pesoAlto
                    * (mediaBaja - mediaAlta) * (mediaBaja - mediaAlta);
            if (entre > mejor) {
                mejor = entre;
                corte = i;
            }
        }
        return min + (corte + 0.5) * (max - min) / (CAJONES - 1);
    }

    private static class Opciones {
        boolean dapi;
        boolean rojo;
        boolean verde;
        String tipoArea;
        boolean fondoAutomatico;
        boolean contarNucleos;

        Opciones(boolean d, boolean r, boolean v, String t, boolean fa) {
            this(d, r, v, t, fa, false);
        }

        Opciones(boolean d, boolean r, boolean v, String t, boolean fa,
                 boolean cn) {
            this.dapi = d;
            this.rojo = r;
            this.verde = v;
            this.tipoArea = t;
            this.fondoAutomatico = fa;
            this.contarNucleos = cn;
        }
    }

    private static class RowData {
        String carpeta;
        int cantidadCelulas = 0;
        double areaTotalNucleos = 0.0;
        double intensidadRojo = 0.0;
        double areaRojo = 0.0;
        double intensidadVerde = 0.0;
        double areaVerde = 0.0;
        // Fondo que efectivamente se resto a cada imagen. Queda en la
        // planilla para que el resultado sea trazable: sin esto no hay modo
        // de saber despues con que se midio.
        double fondoRojo = 0.0;
        double fondoVerde = 0.0;

        // Conteo de nucleos marcados.
        //
        // Se guarda la intensidad de CADA nucleo, no solo el conteo, porque
        // el umbral que separa marcado de no marcado se decide despues de
        // medir toda la tanda: con una sola imagen no hay distribucion que
        // mirar. El conteo se completa al final, en decidirPositivos().
        double[] mediasRojo = null;
        double[] mediasVerde = null;
        int positivosRojo = -1;
        int positivosVerde = -1;
        double umbralRojo = 0.0;
        double umbralVerde = 0.0;

        RowData(String c) {
            this.carpeta = c;
        }

        double porcentaje(int positivos) {
            if (positivos < 0 || this.cantidadCelulas <= 0) return 0.0;
            return 100.0 * positivos / this.cantidadCelulas;
        }
    }
}
