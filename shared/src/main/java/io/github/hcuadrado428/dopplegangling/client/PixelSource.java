package io.github.hcuadrado428.dopplegangling.client;

/** Lo implementan las skins descargadas mediante un mixin. */
public interface PixelSource {
    /** @return 64x64 píxeles ARGB, o {@code null} si la skin todavía no se ha descargado */
    int[] dopplegangling$getPixels();
}
