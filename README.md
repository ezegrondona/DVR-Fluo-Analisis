# DVR Fluo Análisis

[![FIJI](https://img.shields.io/badge/Programa-FIJI%2FImageJ-red.svg)](https://imagej.net/software/fiji/)
[![Licencia](https://img.shields.io/badge/Licencia-BSD--3--Clause-green.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-8%2B-orange.svg)](https://adoptium.net/)
[![DOI](https://zenodo.org/badge/DOI/10.5281/zenodo.23697402.svg)](https://doi.org/10.5281/zenodo.23697402)

<div align="center">
<img src="src/main/resources/DVR-Fluo-Analisis-logo.png" width="300" alt="DVR Fluo Análisis">
</div>

<div align="justify">
  
- Herramienta desarrollada para FIJI/ImageJ que automatiza la cuantificación de la señal de fluorescencia en imágenes de microscopía: segmenta los núcleos marcados con DAPI, mide intensidad y superficie de marca en los canales AF488 y AF594, y cuenta cuántos núcleos están marcados en cada uno.

<div align="center">
  
# Secciones
  
**[![Descarga](https://img.shields.io/badge/-Descarga-brown.svg)](#-descarga)** · **[![Instalación](https://img.shields.io/badge/-Instalación-brown.svg)](#-instalación)** · **[![Guías](https://img.shields.io/badge/-Guías-brown.svg)](#-guía-completa)** · **[![Compilar](https://img.shields.io/badge/-Compilar-brown.svg)](#-compilar-desde-el-código)** · **[![Cómo citar](https://img.shields.io/badge/-Cómo%20citar-brown.svg)](#-cómo-citar)** · **[![Licencia](https://img.shields.io/badge/-Licencia-brown.svg)](#-licencia)**

</div>

---

## ⚠️ Requiere FIJI / ImageJ actualizado.
- Descargalo en: [FIJI/ImageJ](https://imagej.net/software/fiji/downloads)

---

## 🖼️ Qué imágenes espera

El complemento está hecho para imágenes exportadas con **ZEN (Carl Zeiss)**,
y reconoce la estructura y los nombres que ese programa genera.

**Organización.** Una carpeta por campo, y dentro de cada una los canales
de ese campo:

```
Carpeta elegida/
├── Photo-22/
│   ├── Photo_C00(DAPI)_ORG.tif
│   └── Photo_C01(AF488)_ORG.tif
├── Photo-23/
│   ├── Photo_C00(DAPI)_ORG.tif
│   └── Photo_C01(AF594)_ORG.tif
└── ...
```

El nombre de la **carpeta** es lo que identifica a cada fila en la planilla
de resultados.

**Canales.** El canal se reconoce porque el nombre del archivo contiene
`DAPI`, `AF488` o `AF594`. No importa el resto del nombre ni las
mayúsculas: lo único que se busca es ese texto.

Si tus imágenes vienen de otro equipo, alcanza con que respeten esas dos
condiciones —una carpeta por campo y el canal en el nombre del archivo—
para que funcione.

> El complemento **no modifica tus archivos**: no los renombra, no los mueve
> y no los sobrescribe. Solo los lee.

---

## 📥 Descarga

Descargá la última versión del `.jar` desde la sección **Releases** de este repositorio.

- ⬇️ **[Ir a Releases](https://github.com/ezegrondona/DVR-Fluo-Analisis/releases)**

---

## 🔧 Instalación

1. Descargar el `.jar`.
2. Copiarlo en la carpeta `plugins/` de tu instalación de FIJI.
3. Reiniciar FIJI.
4. El plugin aparecerá en el menú `Plugins`.

---

## 📋 Guía Completa

Las dos guías se abren en el navegador, sin descargar nada:

- 📘 **[Guía de Uso](https://github.com/ezegrondona/DVR-Fluo-Analisis/blob/main/docs/Gu%C3%ADa%20de%20Uso%20-%20DVR%20Fluo%20An%C3%A1lisis.pdf)**
- 📐 **[Guía de Calibración de FIJI/ImageJ](https://github.com/ezegrondona/DVR-Fluo-Analisis/blob/main/docs/Gu%C3%ADa%20de%20Calibraci%C3%B3n%20FIJI-ImajeJ.pdf)**

También desde los botones **GUÍA DE USO** y **GUÍA DE CALIBRACIÓN** del propio plugin.

Las **guías viajan dentro del `.jar`**, así que los botones del complemento
las abren con tu lector de PDF, sin internet y sin depender de que esta
dirección siga existiendo. Los enlaces de arriba quedan para consultarlas
desde la web.


---

## 👤 Autor

- **Autor:** Dr. Ezequiel Grondona
- **Institución:** Centro de Microscopía Electrónica — UNC / INICSA / CONICET
- **Contacto:** 📧 ezequiel.grondona@unc.edu.ar

---

## 🔨 Compilar desde el código

El complemento es un proyecto Maven. Con Java 8 o superior y Maven
instalados:

```
mvn clean package
```

El `.jar` listo para usar queda en `target/`. Incluye adentro las
bibliotecas que necesita —Apache POI, Log4j y sus dependencias—, así
que se copia a `plugins/` y funciona.

ImageJ no se empaqueta: la aporta la instalación de FIJI donde se
instale el complemento.

> ⚠️ Al probar una compilación propia, **reemplazá** el `.jar` que ya está
> en `plugins/`, no agregues el nuevo al lado. Dos copias del mismo
> complemento comparten el classpath de FIJI y la máquina virtual carga una
> sola de las dos clases, sin aviso y sin error.

**Pruebas.** En `pruebas/` hay dos verificaciones. Se corren aparte de
Maven, contra el mismo ImageJ, y necesitan pantalla porque ImageJ abre
ventanas.

La primera es del mecanismo del que depende el conteo de núcleos:

```
javac -cp ruta/a/ij.jar -d pruebas pruebas/PruebaConteo.java
java  -cp "ruta/a/ij.jar;pruebas" PruebaConteo
```

Arma una imagen sintética con una cantidad conocida de núcleos, de los
cuales sólo algunos están marcados, y comprueba que se recuperen todos,
que las intensidades medidas sean las que se pintaron y que el corte
automático separe unos de otros. Tiene que decir `BIEN`.

La segunda es de la [selección de núcleos](#-selección-de-núcleos-dapi).
Usa las clases del propio complemento —no una copia—, así que hace falta
el `.jar` que deja `mvn clean package` en `target/`:

```
javac -cp "ruta/a/ij.jar;ruta/al/complemento.jar" -d pruebas pruebas/PruebaSeleccion.java
java  -cp "ruta/a/ij.jar;ruta/al/complemento.jar;pruebas" org.cme.antigravity.PruebaSeleccion
```

Dibuja discos de tamaño y posición conocidos, de modo que la respuesta
correcta sale de cómo se dibujaron y no de lo que el programa devuelve, y
comprueba que Watershed separe los núcleos que se tocan, que el tamaño se
entienda en las unidades de la foto, que lo que toca el borde quede aparte,
que con los valores por defecto salga lo mismo que antes y que la vista
previa y el análisis cuenten lo mismo. Escribe unos archivos en una carpeta
temporal del sistema y la borra al terminar. Tiene que decir `BIEN`.

**Sobre el código fuente.** El original se perdió y se recuperó
descompilando el propio `.jar`; desde entonces se mantiene a mano, y
las correcciones y comentarios que tiene se escribieron sobre ese
código recuperado. Por eso algunos nombres de variable son los que
eligió la herramienta en lugar de los originales. El código publicado
acá es exactamente el que compila el `.jar` que se distribuye.

---

## 🎯 Selección de núcleos (DAPI)

Antes de analizar, el complemento **muestra la primera foto de DAPI con los
núcleos que va a contar**, cada uno con un contorno de color, y espera a que
confirmes que esa es la selección que buscás. Si no lo es, cambiás los
parámetros y actualizás la vista previa. Recién cuando presionás **OK** se
aplican, iguales, a todas las fotos de DAPI. Si cancelás, el análisis se
detiene sin medir nada.

Hace falta porque lo que sale de DAPI no es un dato que se pueda dar por
bueno sin mirarlo. Depende de tres decisiones, y la respuesta correcta
cambia de un material a otro:

- **Método de umbral.** Qué nivel de brillo separa el núcleo del fondo. Un
  umbral demasiado bajo incluye el halo fuera de foco y funde varios núcleos
  en un solo objeto.
- **Tamaño mínimo y máximo.** Desde qué tamaño algo es un núcleo: deja afuera
  los restos y fragmentos, y lo que es demasiado grande para serlo.
- **Separar núcleos pegados (Watershed).** Si dos núcleos que se tocan son uno
  o son dos.

La ventana de confirmación dice cuántos núcleos se cuentan, cuántos tocan el
borde y por eso no se cuentan (se dibujan en rojo), el tamaño mínimo, la
mediana y el máximo de los que se cuentan, y el umbral que calculó el método.
La foto queda abierta mientras decidís: se puede hacer zoom y recorrerla.
**Un solo contorno alrededor de varios núcleos quiere decir que se cuentan
como uno.**

**Lo que confirmás es lo que se ejecuta.** La vista previa y el análisis usan
las mismas funciones, no dos copias del mismo código. Y si cambiás un valor y
presionás OK sin actualizar, el complemento no lo da por bueno: actualiza la
vista previa con lo que escribiste y te pide que confirmes de nuevo.

**Si no tocás nada, el resultado es el de siempre.** Los valores de partida
son los que el complemento usaba antes de que hubiera algo que elegir
(Triangle, tamaño mínimo 10, sin tope, sin Watershed). Dentro de la misma
sesión de FIJI, la carpeta siguiente parte de los últimos valores que
confirmaste.

**Unidades.** El tamaño se expresa en la unidad de calibración de la foto,
al cuadrado: µm² si está calibrada en micras (ver la Guía de Calibración),
píxeles² si no está calibrada. El rótulo de cada campo de la ventana lo dice.

Los valores confirmados quedan **escritos en la planilla**, en una hoja
aparte llamada *Parámetros DAPI*, junto con la foto sobre la que se
confirmaron. La hoja *Resultados* no cambia. Dos conteos de núcleos hechos
con parámetros distintos no son comparables, y sin esa hoja no habría modo
de saber con cuáles se hizo cada uno.

Esta selección es también la base del [conteo de núcleos
marcados](#-conteo-de-núcleos-marcados): los núcleos que se miden en AF488 o
AF594 son estos mismos objetos.

---

## 🔢 Conteo de núcleos marcados

Además de medir intensidad y superficie de marca, el complemento puede
**contar cuántos núcleos están marcados** en AF488 o AF594 —BrdU, por
ejemplo— y dar el porcentaje sobre el total de núcleos de DAPI.

**No se umbraliza el canal de color para contar manchas.** Se reusan los
núcleos que ya segmentó DAPI y se mide cada uno de ellos en el canal
marcado, con el fondo ya descontado.

El motivo no es de prolijidad. Lo que se busca es un **porcentaje**, y un
porcentaje exige que el numerador y el denominador salgan de los mismos
objetos. Umbralizando el color por separado:

- los núcleos pegados se fusionan distinto que en DAPI;
- el descarte de los que tocan el borde cae en otro lado;
- la señal que no es nuclear se cuenta como si lo fuera.

El cociente dejaría de ser un cociente.

### El umbral de positividad

Separar marcados de no marcados es **una decisión**, y el complemento no la
toma solo. Mide todos los núcleos de la tanda, propone un corte
automático —Otsu sobre la distribución de intensidades— y lo muestra con
los números que lo respaldan: cuántos núcleos se midieron, el mínimo, la
mediana y el máximo, cuántos positivos deja ese corte y cuánto promedian
los dos grupos. El usuario lo acepta o lo cambia.

> Un corte automático **siempre** parte la distribución en dos, también
> cuando no hay nada marcado, y el programa no tiene forma de darse cuenta
> solo. Por eso el valor se muestra antes de aplicarlo, y por eso el
> complemento avisa cuando los dos grupos promedian valores parecidos.

El umbral es **uno solo para toda la corrida** —uno por imagen flotaría de
foto en foto y dos campos del mismo animal dejarían de ser comparables— y
**queda escrito en la planilla**, junto al conteo y al porcentaje. Un
porcentaje sin el umbral al lado no se puede defender.

### Qué hace falta

El conteo necesita **DAPI** y al menos **un canal de color**. Si falta
alguno, el complemento lo dice y vuelve al cuadro de configuración.

Si en una carpeta el canal de color no mide lo mismo que el DAPI, esa
carpeta no se cuenta y queda anotado en el **Log** de FIJI: los núcleos son
coordenadas de la imagen de DAPI y sobre otra imagen caerían en otro lado.
La celda de la planilla queda **vacía**, no en cero: un cero diría que se
contaron y no había ninguno.

---

## 🔬 Sustracción del fondo

El fondo se resta a **cada imagen por separado**, porque no es el mismo en
todas las fotos de una tanda: en el material con que se probó esta versión
llegó a variar al doble dentro del mismo canal.

Hay dos modos, y se eligen con la casilla **Automática (SMO)** de la ventana
principal:

- **Automática** (por omisión). El fondo se estima solo, imagen por imagen,
  con el *Silver Mountain Operator*.
- **Manual**. Se mide una vez, dibujando un rectángulo sobre el fondo, y ese
  valor se aplica a todas las imágenes del canal.

En los dos casos, la planilla incluye una columna **Fondo restado** con el
valor que efectivamente se le restó a cada imagen, de modo que el resultado
quede trazable y los dos modos se puedan comparar.

El método automático es el descrito en Silberberg & Grecco,
*Robust and unbiased estimation of the background distribution for automated
quantitative imaging*, J. Opt. Soc. Am. A (2023),
[doi:10.1364/JOSAA.477468](https://doi.org/10.1364/JOSAA.477468).
Si usás esta función en un trabajo publicado, corresponde citar ese artículo
además de este complemento.

---

## 📑 Cómo citar

Si usás DVR Fluo Análisis en un trabajo publicado, citalo. Para una
herramienta científica, la cita es lo que permite que el trabajo de
construirla se reconozca y que otro pueda reproducir lo que hiciste.

> Grondona, E., & De Paul, A. L. (2026). *DVR Fluo Análisis* [software].
> Centro de Microscopía Electrónica, Universidad Nacional de Córdoba —
> INICSA (CONICET–UNC). https://doi.org/10.5281/zenodo.23697402

El repositorio incluye un archivo [`CITATION.cff`](CITATION.cff):
GitHub lo lee y muestra el botón **«Cite this repository»** arriba a
la derecha, que da la cita ya formateada en APA y en BibTeX.

**Sobre el DOI.** El de arriba es el *concept DOI*: apunta siempre a
la versión más reciente, así que una cita hecha hoy sigue sirviendo
cuando se publique una versión nueva. Si necesitás citar una versión
puntual —por ejemplo para que otro reproduzca exactamente tu análisis—
cada una tiene el suyo, listado en la solapa *Versions* del
[registro en Zenodo](https://doi.org/10.5281/zenodo.23697402).

---

## 📄 Licencia

**BSD 3-Clause.** Podés usar, modificar, redistribuir e incluso vender
obras derivadas, con dos condiciones: conservar el aviso de copyright
y la licencia, y no usar el nombre del autor ni el de la
institución para promocionar derivados sin permiso. El texto completo
está en [`LICENSE`](LICENSE).

El `.jar` que se distribuye empaqueta bibliotecas de terceros que
conservan sus propias licencias, todas permisivas y compatibles. Están
detalladas en [`THIRD-PARTY-NOTICES.txt`](THIRD-PARTY-NOTICES.txt).

---

 🔙 **[INICIO](https://github.com/ezegrondona)**

</div>
