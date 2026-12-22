package com.cinesnack.catalog.controller;

import com.cinesnack.catalog.repository.KhoPoster;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("prod")
public class DieuKhienPoster {
    private final KhoPoster kho;

    public DieuKhienPoster(KhoPoster kho) {
        this.kho = kho;
    }

    @GetMapping(value = "/posters/{ma}.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> doc(@PathVariable("ma") UUID ma) {
        return ResponseEntity.of(kho.doc(ma));
    }
}
