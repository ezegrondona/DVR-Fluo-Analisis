// Prueba del mecanismo del que depende todo el conteo.
//
// POR QUE EXISTE
//
//   El conteo de nucleos marcados se apoya en que
//   ParticleAnalyzer.setRoiManager(rm) desvie las particulas al gestor de
//   selecciones que le pasamos, y no al global de Fiji. Si eso no
//   funcionara, getRoisAsArray() devolveria un arreglo vacio, no habria
//   nucleos que medir, y la planilla saldria con CERO marcados en todas
//   las carpetas. Sin un solo error.
//
//   Es exactamente el tipo de falla que compila bien y se descubre tarde.
//
// QUE HACE
//
//   Arma una imagen sintetica con una cantidad conocida de discos
//   —cinco brillantes y tres apagados—, la segmenta igual que procesarDapi,
//   y comprueba tres cosas:
//
//     1. que lleguen tantas selecciones como discos hay;
//     2. que midiendo cada seleccion sobre un segundo canal se recuperen
//        las intensidades que se pintaron;
//     3. que el corte de Otsu separe los cinco de los tres.

import ij.IJ;
import ij.ImagePlus;
import ij.Prefs;
import ij.gui.OvalRoi;
import ij.gui.Roi;
import ij.measure.Measurements;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.process.ByteProcessor;
import ij.process.ImageStatistics;
import java.util.Arrays;

public class PruebaConteo {

    static final int ANCHO = 400, ALTO = 300, RADIO = 18;
    // Centros bien separados y lejos del borde: el «exclude» de
    // procesarDapi descarta lo que toca el borde, y aca no queremos que
    // descarte nada.
    static final int[][] CENTROS = {
        {60, 60}, {160, 60}, {260, 60}, {60, 160}, {160, 160},
        {260, 160}, {60, 240}, {200, 240}
    };
    // Los tres ultimos son los apagados.
    static final int MARCADOS = 5;
    static final double INTENSIDAD_ALTA = 200.0, INTENSIDAD_BAJA = 12.0;

    public static void main(String[] args) {
        int fallas = 0;

        // --- el canal DAPI: todos los nucleos, todos brillantes
        ByteProcessor dapi = new ByteProcessor(ANCHO, ALTO);
        dapi.setColor(255);
        for (int[] c : CENTROS) {
            dapi.fillOval(c[0] - RADIO, c[1] - RADIO, 2 * RADIO, 2 * RADIO);
        }
        ImagePlus impDapi = new ImagePlus("dapi", dapi);

        // --- el canal de la marca: solo los primeros cinco
        ByteProcessor marca = new ByteProcessor(ANCHO, ALTO);
        marca.setColor((int) INTENSIDAD_BAJA);
        marca.fill();
        marca.setColor((int) INTENSIDAD_ALTA);
        for (int i = 0; i < MARCADOS; ++i) {
            int[] c = CENTROS[i];
            marca.fillOval(c[0] - RADIO, c[1] - RADIO, 2 * RADIO, 2 * RADIO);
        }
        ImagePlus impMarca = new ImagePlus("marca", marca);

        // --- 1. segmentar como procesarDapi y quedarse con las selecciones
        IJ.setAutoThreshold(impDapi, "Triangle dark");
        Prefs.blackBackground = true;
        IJ.run(impDapi, "Convert to Mask", "");

        RoiManager rm = new RoiManager(false);
        ParticleAnalyzer.setRoiManager(rm);
        IJ.run(impDapi, "Analyze Particles...",
               "size=10-Infinity show=Nothing exclude add");
        Roi[] rois = rm.getRoisAsArray();
        ParticleAnalyzer.setRoiManager(null);

        System.out.println("discos pintados      : " + CENTROS.length);
        System.out.println("selecciones obtenidas: " + rois.length);
        if (rois.length != CENTROS.length) {
            System.out.println("  MAL: no llegaron los nucleos al gestor de "
                    + "selecciones");
            ++fallas;
        }

        // --- 2. medir cada nucleo en el canal de la marca
        double[] medias = new double[rois.length];
        for (int k = 0; k < rois.length; ++k) {
            impMarca.setRoi(rois[k]);
            ImageStatistics st = impMarca.getStatistics(Measurements.MEAN);
            medias[k] = st.mean;
        }
        impMarca.deleteRoi();
        double[] orden = medias.clone();
        Arrays.sort(orden);
        if (orden.length > 0) {
            System.out.println("intensidades         : minima "
                    + IJ.d2s(orden[0], 1) + "   maxima "
                    + IJ.d2s(orden[orden.length - 1], 1));
            if (orden[0] > 20.0 || orden[orden.length - 1] < 180.0) {
                System.out.println("  MAL: las intensidades medidas no son "
                        + "las que se pintaron");
                ++fallas;
            }
        }

        // --- 3. el corte de Otsu tiene que separar 5 de 3
        double umbral = otsu(orden);
        int positivos = 0;
        for (double v : medias) {
            if (v >= umbral) ++positivos;
        }
        System.out.println("umbral de Otsu       : " + IJ.d2s(umbral, 1));
        System.out.println("positivos            : " + positivos
                + "   (esperados " + MARCADOS + ")");
        if (positivos != MARCADOS) {
            System.out.println("  MAL: el corte no separo los marcados");
            ++fallas;
        }

        System.out.println("");
        System.out.println(fallas == 0
                ? "BIEN - el conteo se apoya en algo que funciona"
                : fallas + " FALLA(S)");
        System.exit(fallas == 0 ? 0 : 1);
    }

    // Copia exacta de umbralOtsu() del complemento.
    static double otsu(double[] ordenados) {
        int n = ordenados.length;
        if (n < 2) return n == 1 ? ordenados[0] : 0.0;
        double min = ordenados[0], max = ordenados[n - 1];
        if (max <= min) return min;
        int CAJONES = 256;
        int[] h = new int[CAJONES];
        for (double v : ordenados) {
            h[(int) ((v - min) / (max - min) * (CAJONES - 1))]++;
        }
        double sumaTotal = 0.0;
        for (int i = 0; i < CAJONES; ++i) sumaTotal += (double) i * h[i];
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
            if (entre > mejor) { mejor = entre; corte = i; }
        }
        return min + (corte + 0.5) * (max - min) / (CAJONES - 1);
    }
}
