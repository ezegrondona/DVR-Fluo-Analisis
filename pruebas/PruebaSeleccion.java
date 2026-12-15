// Prueba de la seleccion de nucleos de DAPI.
//
// POR QUE EXISTE
//
//   Antes de analizar, el complemento le muestra al usuario la primera foto
//   de DAPI con los nucleos que va a contar, y le deja cambiar tres cosas:
//   el metodo de umbral, el tamano minimo y maximo, y si se separan los
//   nucleos que se tocan. Lo que el usuario aprueba se aplica despues a
//   todas las fotos.
//
//   Hay dos maneras de que eso salga mal sin que nadie lo note:
//
//     - que lo que se ve no sea lo que se ejecuta: la vista previa segmenta
//       de una manera y el lote de otra, y el usuario aprueba una seleccion
//       distinta de la que se mide;
//     - que un parametro no haga lo que dice: un Watershed que no parte
//       nada, un tamano que se lee en pixeles cuando la foto esta en micras.
//
//   Las dos compilan bien y no tiran ningun error. El conteo sale igual,
//   solo que mal.
//
// QUE HACE
//
//   Usa las clases del complemento tal como estan, no una copia. Arma
//   imagenes sinteticas con discos de tamano y posicion conocidos: la
//   respuesta correcta sale de como se dibujaron, no de lo que el programa
//   devuelve. Y comprueba:
//
//     1. que los parametros se escriban y se lean bien, y que "la primera
//        foto" sea siempre la misma;
//     2. que sin Watershed dos nucleos que se tocan cuenten como uno, y con
//        Watershed como dos;
//     3. que el tamano se entienda en las unidades de la foto: micras
//        cuadradas si esta calibrada, pixeles cuadrados si no;
//     4. que lo que toca el borde quede aparte de lo que se cuenta;
//     5. que con los valores por defecto salga lo mismo que antes de que
//        hubiera algo que elegir;
//     6. que la foto original no se toque;
//     7. que la vista previa y el lote cuenten lo mismo, con varios juegos
//        de parametros.
//
//   Escribe unos pocos archivos en una carpeta temporal del sistema y la
//   borra al terminar. No toca nada mas.
//
// COMO SE CORRE
//
//   Hace falta pantalla (ImageJ abre ventanas) y el .jar que deja
//   "mvn clean package" en target/. Desde la carpeta del proyecto:
//
//     javac -cp "ruta/a/ij.jar;ruta/al/complemento.jar" -d pruebas pruebas/PruebaSeleccion.java
//     java  -cp "ruta/a/ij.jar;ruta/al/complemento.jar;pruebas" org.cme.antigravity.PruebaSeleccion
//
//   Tiene que decir BIEN.

package org.cme.antigravity;

import ij.IJ;
import ij.ImagePlus;
import ij.Prefs;
import ij.gui.Roi;
import ij.measure.Calibration;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.process.ByteProcessor;
import ij.process.ImageProcessor;
import ij.process.ShortProcessor;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.cme.antigravity.DVR_Fluo_Analisis.ParametrosDapi;
import org.cme.antigravity.DVR_Fluo_Analisis.Seleccion;

public class PruebaSeleccion {

    static int fallas = 0;

    // Los caracteres con tilde van por codigo y no escritos en el archivo:
    // asi la prueba compila igual con cualquier codificacion por defecto.
    static final String MU = String.valueOf((char) 0xB5);          // micro
    static final String CUADRADO = String.valueOf((char) 0xB2);    // superindice 2
    static final String I_ACENTO = String.valueOf((char) 0xED);
    static final String INFINITO = String.valueOf((char) 0x221E);
    static final String MINIMO = "m" + I_ACENTO + "nimo";
    static final String MAXIMO = "m" + String.valueOf((char) 0xE1) + "ximo";

    static void verifica(boolean bien, String que) {
        System.out.println((bien ? "  bien  " : "  MAL   ") + que);
        if (!bien) ++fallas;
    }

    static void seccion(String titulo) {
        System.out.println("");
        System.out.println(titulo);
    }

    // ------------------------------------------------------------------
    //  La escena: discos de posicion y tamano conocidos
    // ------------------------------------------------------------------

    static final int ANCHO = 400, ALTO = 300;
    static final double MICRAS_POR_PIXEL = 0.5;          // un pixel = 0.25 micras cuadradas

    // centro x, centro y, radio. En pixeles, y con la escena calibrada:
    //
    //   par pegado   dos discos de radio 20 con los centros a 32 px: se
    //                solapan y forman un solo objeto con un cuello en el
    //                medio. Son DOS nucleos que se tocan.
    //   chico        radio 3  ->  unos  29 px  ->  unos   7 micras cuadradas
    //   mediano      radio 8  ->  unos 200 px  ->  unos  50 micras cuadradas
    //   grande       radio 14 ->  unos 610 px  ->  unos 150 micras cuadradas
    //   borde        radio 10 con el centro a 4 px del borde izquierdo: la
    //                imagen lo corta y quedan unos 235 px (unas 59 micras
    //                cuadradas). Es un nucleo que toca el borde.
    static final int[][] PAR_PEGADO = {{80, 80, 20}, {112, 80, 20}};
    static final int[] CHICO = {200, 60, 3};
    static final int[] MEDIANO = {260, 100, 8};
    static final int[] GRANDE = {330, 200, 14};
    static final int[] BORDE = {4, 250, 10};

    static final int[][] ESCENA = {
        PAR_PEGADO[0], PAR_PEGADO[1], CHICO, MEDIANO, GRANDE, BORDE
    };

    /** Escena de 8 bits: fondo 20, discos 200. */
    static ImagePlus escena8(double micrasPorPixel) {
        ByteProcessor ip = new ByteProcessor(ANCHO, ALTO);
        pintar(ip, 20, 200);
        return nueva(ip, micrasPorPixel);
    }

    /** La misma escena en 16 bits, como salen las fotos del microscopio. */
    static ImagePlus escena16(double micrasPorPixel) {
        ShortProcessor ip = new ShortProcessor(ANCHO, ALTO);
        pintar(ip, 2000, 40000);
        return nueva(ip, micrasPorPixel);
    }

    static void pintar(ImageProcessor ip, int fondo, int disco) {
        ip.setColor(fondo);
        ip.fill();
        ip.setColor(disco);
        for (int[] d : ESCENA) {
            ip.fillOval(d[0] - d[2], d[1] - d[2], 2 * d[2], 2 * d[2]);
        }
        // En 16 bits el rango de visualizacion se calcula al crear la imagen,
        // cuando todavia esta vacia. Sin esto la conversion a 8 bits escala
        // con un rango equivocado. Las fotos que se leen del disco no tienen
        // el problema: el rango se calcula al abrirlas.
        ip.resetMinAndMax();
    }

    static ImagePlus nueva(ImageProcessor ip, double micrasPorPixel) {
        ImagePlus imp = new ImagePlus("escena", ip);
        if (micrasPorPixel > 0) {
            Calibration c = imp.getCalibration();
            c.pixelWidth = micrasPorPixel;
            c.pixelHeight = micrasPorPixel;
            c.setUnit(MU + "m");
        }
        return imp;
    }

    static ParametrosDapi parametros(String metodo, double min, double max, boolean watershed) {
        return new ParametrosDapi(metodo, min, max, watershed);
    }

    static final double SIN_TOPE = Double.POSITIVE_INFINITY;

    static void cuenta(String que, ImagePlus imp, ParametrosDapi p, int contados, int bordes) {
        Seleccion s = DVR_Fluo_Analisis.seleccionarNucleos(imp, p);
        verifica(s.contados.length == contados && s.bordes.length == bordes,
                que + ": " + s.contados.length + " nucleos y " + s.bordes.length
                + " en el borde (se esperaba " + contados + " y " + bordes + ")");
    }

    static void rechaza(String min, String max, String fragmento, String que) {
        try {
            DVR_Fluo_Analisis.interpretarParametros("Otsu", min, max, false);
            verifica(false, que + ": se esperaba un rechazo y se acepto");
        } catch (IllegalArgumentException e) {
            verifica(e.getMessage().contains(fragmento), que + ": rechazado con un mensaje que habla del "
                    + fragmento);
        }
    }

    static void borrar(File f) {
        File[] hijos = f.listFiles();
        if (hijos != null) for (File h : hijos) borrar(h);
        f.delete();
    }

    public static void main(String[] args) throws Exception {
        File temporal = Files.createTempDirectory("dvr_prueba_seleccion").toFile();
        try {
            parametrosYTexto();
            fotos(temporal);
            segmentacion();
            comoAntes();
            laOriginalNoSeToca();
            vistaPreviaYLote(temporal);
        } finally {
            borrar(temporal);
        }

        System.out.println("");
        System.out.println(fallas == 0
                ? "BIEN - lo que se ve en la vista previa es lo que se mide"
                : fallas + " FALLA(S)");
        System.exit(fallas == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------
    //  1. Parametros
    // ------------------------------------------------------------------

    static void parametrosYTexto() {
        seccion("1. Los parametros se escriben y se leen bien");

        ParametrosDapi d = ParametrosDapi.porDefecto();
        verifica(d.metodo.equals("Triangle") && d.tamMin == 10.0 && d.tamMax == SIN_TOPE && !d.watershed,
                "por defecto son los de siempre: Triangle, 10, sin tope, sin Watershed");
        verifica(d.opcionesTamano().equals("size=10-Infinity"),
                "por defecto el tramo de tamano es el mismo texto que usaba el complemento");
        verifica(parametros("Otsu", 0.0001, 250.0, true).opcionesTamano().equals("size=0.0001-250"),
                "un minimo chico no se escribe en notacion cientifica (ImageJ la parte en el guion)");
        verifica(DVR_Fluo_Analisis.numeroPlano(12.5).equals("12.5")
                        && DVR_Fluo_Analisis.numeroPlano(1e10).equals("10000000000")
                        && DVR_Fluo_Analisis.numeroPlano(1e-7).equals("0.0000001"),
                "los numeros salen siempre en notacion decimal plana");

        ParametrosDapi a = parametros("Otsu", 10.0, SIN_TOPE, true);
        ParametrosDapi b = parametros("Otsu", 10.0, SIN_TOPE, true);
        b.unidad = "otra";
        b.foto = "otra";
        verifica(a.equals(b) && a.hashCode() == b.hashCode(),
                "dos juegos iguales son iguales aunque la foto y la unidad anotadas difieran");
        verifica(!a.equals(parametros("Yen", 10.0, SIN_TOPE, true)), "cambiar el metodo los hace distintos");
        verifica(!a.equals(parametros("Otsu", 11.0, SIN_TOPE, true)), "cambiar el minimo los hace distintos");
        verifica(!a.equals(parametros("Otsu", 10.0, 500.0, true)), "cambiar el maximo los hace distintos");
        verifica(!a.equals(parametros("Otsu", 10.0, SIN_TOPE, false)), "cambiar Watershed los hace distintos");

        ParametrosDapi p = DVR_Fluo_Analisis.interpretarParametros("Otsu", "12,5", "300", true);
        verifica(p.metodo.equals("Otsu") && p.tamMin == 12.5 && p.tamMax == 300.0 && p.watershed,
                "lee metodo, minimo con coma decimal, maximo y Watershed");
        verifica(DVR_Fluo_Analisis.interpretarParametros("Otsu", "10", "", false).tamMax == SIN_TOPE,
                "un maximo vacio es lo mismo que sin tope");
        verifica(DVR_Fluo_Analisis.interpretarParametros("Otsu", "10", " Infinity ", false).tamMax == SIN_TOPE
                        && DVR_Fluo_Analisis.interpretarParametros("Otsu", "10", "inf", false).tamMax == SIN_TOPE
                        && DVR_Fluo_Analisis.interpretarParametros("Otsu", "10", INFINITO, false).tamMax == SIN_TOPE,
                "\"Infinity\", \"inf\" y el simbolo de infinito valen como sin tope");
        verifica(DVR_Fluo_Analisis.interpretarParametros("Otsu", "0", "", false).tamMin == 0.0,
                "un minimo de cero se acepta (no descarta nada)");

        rechaza("abc", "", MINIMO, "un minimo que no es un numero");
        rechaza("", "", MINIMO, "un minimo vacio");
        rechaza("-1", "", MINIMO, "un minimo negativo");
        rechaza("Infinity", "", MINIMO, "un minimo infinito");
        rechaza("10", "abc", MAXIMO, "un maximo que no es un numero");
        rechaza("10", "0", MAXIMO, "un maximo de cero");
        rechaza("10", "-5", MAXIMO, "un maximo negativo");
        rechaza("100", "50", MAXIMO, "un maximo menor que el minimo");

        Calibration cal = new Calibration();
        verifica(DVR_Fluo_Analisis.unidadArea(cal).equals("p" + I_ACENTO + "xeles" + CUADRADO),
                "una foto sin calibrar da el area en pixeles cuadrados");
        cal.pixelWidth = 0.25;
        cal.pixelHeight = 0.25;
        cal.setUnit(MU + "m");
        verifica(DVR_Fluo_Analisis.unidadArea(cal).equals(MU + "m" + CUADRADO),
                "una foto calibrada en micras da el area en micras cuadradas");
    }

    // ------------------------------------------------------------------
    //  Que foto es "la primera"
    // ------------------------------------------------------------------

    static void fotos(File temporal) throws Exception {
        seccion("1. (cont.) La primera foto es siempre la misma");

        File raiz = new File(temporal, "fotos");
        // Se crean en desorden a proposito: File.listFiles() no garantiza
        // ningun orden y "la primera foto" tiene que ser siempre la misma.
        //
        // LIMITE DE ESTA COMPROBACION: Windows (NTFS) ya devuelve los
        // nombres en orden alfabetico, asi que aca no puede fallar ni
        // quitando el ordenamiento del complemento (se probo). Solo sirve
        // en sistemas donde el orden depende del disco, como Linux.
        for (String campo : new String[]{"Photo-30", "Photo-21", "Photo-25"}) {
            File c = new File(raiz, campo);
            c.mkdirs();
            new File(c, "Photo_C01(AF594)_ORG.tif").createNewFile();
            new File(c, "Photo_C00(DAPI)_ORG.tif").createNewFile();
            new File(c, "notas.txt").createNewFile();
        }
        List<File> l = DVR_Fluo_Analisis.fotosDapi(raiz);
        verifica(l.size() == 3
                        && l.get(0).getParentFile().getName().equals("Photo-21")
                        && l.get(1).getParentFile().getName().equals("Photo-25")
                        && l.get(2).getParentFile().getName().equals("Photo-30"),
                "una foto de DAPI por campo, y siempre en el mismo orden (la primera es Photo-21)");
        verifica(l.get(0).getName().contains("DAPI"), "solo cuenta las de DAPI, no las de otros canales");

        File suelta = new File(temporal, "sueltas");
        suelta.mkdirs();
        new File(suelta, "A_C00(DAPI)_ORG.tif").createNewFile();
        new File(suelta, "A_C01(AF488)_ORG.tif").createNewFile();
        verifica(DVR_Fluo_Analisis.fotosDapi(suelta).size() == 1,
                "sin subcarpetas busca las fotos en la propia carpeta, como el lote");
        verifica(DVR_Fluo_Analisis.fotosDapi(new File(temporal, "no_existe")).isEmpty(),
                "una carpeta que no existe no da fotos ni falla");
    }

    // ------------------------------------------------------------------
    //  2, 3 y 4. Que se selecciona
    // ------------------------------------------------------------------

    static void segmentacion() {
        seccion("2. Nucleos que se tocan: Watershed los parte (foto calibrada, 0.5 micras por pixel)");

        // Con min 10 micras cuadradas el chico (unas 7) queda afuera. Quedan el
        // par pegado, el mediano y el grande: tres objetos sin Watershed, y con
        // Watershed el par se parte en dos: cuatro. El del borde no se cuenta
        // nunca, pero se informa aparte.
        ImagePlus e = escena8(MICRAS_POR_PIXEL);
        cuenta("sin Watershed el par pegado es UN objeto", e, parametros("Otsu", 10.0, SIN_TOPE, false), 3, 1);
        cuenta("con Watershed el par pegado son DOS", e, parametros("Otsu", 10.0, SIN_TOPE, true), 4, 1);

        seccion("3. El tamano se entiende en las unidades de la foto");

        // Foto calibrada: 10 es micras cuadradas, 0.25 micras cuadradas el pixel.
        cuenta("calibrada, minimo 10: el chico (7 micras cuadradas) queda afuera", e,
                parametros("Otsu", 10.0, SIN_TOPE, false), 3, 1);
        cuenta("calibrada, minimo 5: el chico entra", e,
                parametros("Otsu", 5.0, SIN_TOPE, false), 4, 1);
        cuenta("calibrada, maximo 100: solo el mediano (50), no el grande (150) ni el par", e,
                parametros("Otsu", 10.0, 100.0, false), 1, 1);
        cuenta("calibrada, maximo 100 con Watershed: las mitades del par (unas 250 c/u) siguen siendo grandes", e,
                parametros("Otsu", 10.0, 100.0, true), 1, 1);

        // Foto sin calibrar: el mismo 10 son pixeles cuadrados, y el chico (29 px) entra.
        ImagePlus sinCal = escena8(0.0);
        cuenta("sin calibrar, minimo 10: el chico (29 pixeles) entra", sinCal,
                parametros("Otsu", 10.0, SIN_TOPE, false), 4, 1);
        cuenta("sin calibrar, minimo 40: el chico (29 pixeles) queda afuera", sinCal,
                parametros("Otsu", 40.0, SIN_TOPE, false), 3, 1);
        cuenta("sin calibrar, maximo 300: el par y el grande son mas grandes que eso", sinCal,
                parametros("Otsu", 10.0, 300.0, false), 2, 1);

        // Los tamanos que se informan estan en las unidades de la foto.
        Seleccion s = DVR_Fluo_Analisis.seleccionarNucleos(e, parametros("Otsu", 10.0, 100.0, false));
        verifica(s.areas.length == 1 && s.areas[0] > 40 && s.areas[0] < 60,
                "el area del mediano sale en micras cuadradas (unas 50): " + Arrays.toString(s.areas));
        Seleccion grandes = DVR_Fluo_Analisis.seleccionarNucleos(e, parametros("Otsu", 100.0, 200.0, false));
        verifica(grandes.areas.length == 1 && grandes.areas[0] > 130 && grandes.areas[0] < 170,
                "el area del grande sale en micras cuadradas (unas 150): " + Arrays.toString(grandes.areas));

        seccion("4. Lo que toca el borde queda aparte");
        Seleccion t = DVR_Fluo_Analisis.seleccionarNucleos(e, parametros("Otsu", 10.0, SIN_TOPE, true));
        boolean bordeEnBordes = t.bordes.length == 1 && t.bordes[0].getBounds().x == 0;
        verifica(bordeEnBordes, "el disco cortado por el borde izquierdo esta en la lista de los que no se cuentan");
        boolean ningunoEnContados = true;
        for (Roi r : t.contados) {
            if (r.getBounds().x == 0) ningunoEnContados = false;
        }
        verifica(ningunoEnContados, "y ninguno de los que se cuentan toca ese borde");
    }

    // ------------------------------------------------------------------
    //  5. Los valores por defecto hacen lo de antes
    // ------------------------------------------------------------------

    /** Lo que hacia procesarDapi antes de que hubiera algo que elegir:
     *  Triangle, mascara, y Analyze Particles con size=10-Infinity y exclude. */
    static int comoSeHacia(ImagePlus original) {
        ImagePlus imp = original.duplicate();
        IJ.run(imp, "8-bit", "");
        IJ.setAutoThreshold(imp, "Triangle dark");
        Prefs.blackBackground = true;
        IJ.run(imp, "Convert to Mask", "");
        RoiManager rm = new RoiManager(false);
        ParticleAnalyzer.setRoiManager(rm);
        IJ.run(imp, "Analyze Particles...", "size=10-Infinity show=Nothing exclude add");
        int n = rm.getRoisAsArray().length;
        ParticleAnalyzer.setRoiManager(null);
        rm.reset();
        rm.close();
        return n;
    }

    static void comoAntes() {
        seccion("5. Con los valores por defecto sale lo mismo que antes");

        ImagePlus[] fotos = {escena16(MICRAS_POR_PIXEL), escena8(MICRAS_POR_PIXEL)};
        String[] nombres = {"de 16 bits", "de 8 bits"};
        for (int i = 0; i < fotos.length; ++i) {
            int antes = comoSeHacia(fotos[i]);
            int ahora = DVR_Fluo_Analisis.seleccionarNucleos(fotos[i], ParametrosDapi.porDefecto()).contados.length;
            verifica(antes == ahora && ahora > 0,
                    "escena " + nombres[i] + ": el codigo de antes contaba " + antes
                    + " y el de ahora cuenta " + ahora);
        }
    }

    // ------------------------------------------------------------------
    //  6. La foto original no se toca
    // ------------------------------------------------------------------

    static void laOriginalNoSeToca() {
        seccion("6. La foto original no se toca");

        ImagePlus e = escena16(MICRAS_POR_PIXEL);
        short[] antes = ((short[]) e.getProcessor().getPixels()).clone();
        DVR_Fluo_Analisis.seleccionarNucleos(e, parametros("Otsu", 10.0, SIN_TOPE, true));
        verifica(e.getBitDepth() == 16, "sigue siendo de 16 bits (la seleccion se calcula en 8 sobre una copia)");
        verifica(Arrays.equals(antes, (short[]) e.getProcessor().getPixels()), "no cambio ni un pixel");
        verifica(e.getProcessor().getMinThreshold() == ImageProcessor.NO_THRESHOLD, "no le quedo ningun umbral puesto");
    }

    // ------------------------------------------------------------------
    //  7. Lo que se ve es lo que se mide
    // ------------------------------------------------------------------

    static int campo(Object fila, String nombre) throws Exception {
        Field f = fila.getClass().getDeclaredField(nombre);
        f.setAccessible(true);
        return f.getInt(fila);
    }

    static double campoReal(Object fila, String nombre) throws Exception {
        Field f = fila.getClass().getDeclaredField(nombre);
        f.setAccessible(true);
        return f.getDouble(fila);
    }

    static void vistaPreviaYLote(File temporal) throws Exception {
        seccion("7. La vista previa y el lote cuentan lo mismo");

        // Una carpeta como las del microscopio, con una foto de DAPI de 16
        // bits calibrada. El lote la lee del disco, igual que con las reales.
        File campoDir = new File(new File(temporal, "lote"), "campo1");
        campoDir.mkdirs();
        File tif = new File(campoDir, "Photo_C00(DAPI)_ORG.tif");
        IJ.saveAsTiff(escena16(MICRAS_POR_PIXEL), tif.getAbsolutePath());

        Method procesarDapi = DVR_Fluo_Analisis.class.getDeclaredMethod("procesarDapi",
                File.class, Map.class, Map.class, ParametrosDapi.class);
        procesarDapi.setAccessible(true);
        Field fRois = Class.forName("org.cme.antigravity.DVR_Fluo_Analisis$Nucleos").getDeclaredField("rois");
        fRois.setAccessible(true);

        Object[][] casos = {
            {"los de siempre (Triangle, 10, sin tope)", ParametrosDapi.porDefecto()},
            {"Otsu + Watershed, minimo 10", parametros("Otsu", 10.0, SIN_TOPE, true)},
            {"Otsu + Watershed, minimo 10, maximo 100", parametros("Otsu", 10.0, 100.0, true)},
            {"Otsu, sin Watershed, minimo 5", parametros("Otsu", 5.0, SIN_TOPE, false)},
        };
        for (Object[] caso : casos) {
            ParametrosDapi p = (ParametrosDapi) caso[1];

            // Lo que ve el usuario.
            ImagePlus foto = IJ.openImage(tif.getAbsolutePath());
            Seleccion vista = DVR_Fluo_Analisis.seleccionarNucleos(foto, p);
            double areaVista = 0.0;
            for (double a : vista.areas) areaVista += a;

            // Lo que hace el lote, con el mismo codigo que usa en el analisis.
            Map<String, Object> datos = new LinkedHashMap<String, Object>();
            Map<String, Object> nucleos = new LinkedHashMap<String, Object>();
            procesarDapi.invoke(new DVR_Fluo_Analisis(), new File(temporal, "lote"), datos, nucleos, p);
            Object fila = datos.get("campo1");
            int enLote = fila == null ? -1 : campo(fila, "cantidadCelulas");
            double areaLote = fila == null ? -1.0 : campoReal(fila, "areaTotalNucleos");
            Roi[] recuperadas = nucleos.get("campo1") == null ? new Roi[0]
                    : (Roi[]) fRois.get(nucleos.get("campo1"));

            verifica(vista.contados.length == enLote,
                    caso[0] + ": la vista previa cuenta " + vista.contados.length + " y el lote " + enLote);
            verifica(recuperadas.length == vista.contados.length,
                    caso[0] + ": el lote deja " + recuperadas.length + " selecciones para medir, la vista previa mostro "
                    + vista.contados.length);
            verifica(Math.abs(areaVista - areaLote) <= 0.001 * Math.max(areaLote, 1.0),
                    caso[0] + ": area total " + IJ.d2s(areaVista, 1) + " en la vista previa, " + IJ.d2s(areaLote, 1) + " en el lote");
        }
    }
}
