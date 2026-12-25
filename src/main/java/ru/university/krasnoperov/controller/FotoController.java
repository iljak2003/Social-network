package ru.university.krasnoperov.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import ru.university.krasnoperov.api.CreateFotoRequest;
import ru.university.krasnoperov.exception.FotoNotFoundException;
import ru.university.krasnoperov.service.FotoService;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/users/{id}/photos")
public class FotoController {
    private final FotoService photos;

    public FotoController(FotoService photos) {
        this.photos = photos;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public void create(@PathVariable UUID id, @ModelAttribute CreateFotoRequest request,
                       @RequestParam MultipartFile file) throws IOException {
        photos.uploadFoto(id, request.getFotoName(), file);
    }

    @GetMapping
    public List<String> list(@PathVariable UUID id, @RequestParam UUID viewer) {
        return photos.getFotos(viewer, id);
    }

    @GetMapping(value = "/file", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public byte[] download(@PathVariable UUID id, @RequestParam UUID viewer,
                           @RequestParam String fotoName) throws IOException {
        return photos.download(viewer, id, fotoName);
    }

    @DeleteMapping
    public void delete(@PathVariable UUID id, @RequestParam String fotoName) {
        photos.deleteFoto(id, fotoName);
    }

    @PostMapping("/likes")
    public void like(@PathVariable UUID id, @RequestParam UUID viewer, @RequestParam String fotoName) {
        photos.rateFoto(viewer, id, fotoName);
    }

    @DeleteMapping("/likes")
    public void unlike(@PathVariable UUID id, @RequestParam UUID viewer, @RequestParam String fotoName) {
        photos.removeLike(viewer, id, fotoName);
    }

    @GetMapping("/liked")
    public boolean liked(@PathVariable UUID id, @RequestParam UUID viewer, @RequestParam String fotoName) {
        return photos.hasLiked(viewer, id, fotoName);
    }

    @GetMapping("/likes")
    public int likes(@PathVariable UUID id, @RequestParam UUID viewer, @RequestParam String fotoName) {
        return photos.getFotoLikes(viewer, id, fotoName).orElseThrow(FotoNotFoundException::new);
    }
}
