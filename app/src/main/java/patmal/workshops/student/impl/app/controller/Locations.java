package patmal.workshops.student.impl.app.controller;

import java.net.URI;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** The {@code Location} header of a 201 answer. */
final class Locations {

    private Locations() {
    }

    /** The address of the current request (a POST to a list) followed by the id of the new element. */
    static URI ofNew(Object id) {
        return ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}").buildAndExpand(id).toUri();
    }
}
