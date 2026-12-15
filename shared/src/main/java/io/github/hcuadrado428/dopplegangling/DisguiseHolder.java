package io.github.hcuadrado428.dopplegangling;

/** Lo implementa cada jugador del servidor mediante un mixin. */
public interface DisguiseHolder {
    /** @return la identidad que imita, o {@code null} */
    Owner dopplegangling$getOwner();

    void dopplegangling$setOwner(Owner owner);

    float dopplegangling$getDistortion();

    void dopplegangling$setDistortion(float distortion);
}
