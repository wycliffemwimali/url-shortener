package com.apa.shortener.controller;

import com.apa.shortener.dto.request.CreateLinkRequest;
import com.apa.shortener.dto.response.LinkPageResponse;
import com.apa.shortener.dto.response.LinkResponse;
import com.apa.shortener.dto.response.PaginationResponse;
import com.apa.shortener.mapper.LinkResponseMapper;
import com.apa.shortener.service.LinkService;
import java.net.URI;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/links")
public class LinkController {
    private final LinkService service;
    private final LinkResponseMapper mapper;

    public LinkController(LinkService service, LinkResponseMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<LinkResponse> create(@Valid @RequestBody CreateLinkRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        var result = service.create(request.originalUrl(), key);
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED)
                .location(URI.create("/api/v1/links/" + result.link().code()))
                .header("Idempotency-Replayed", Boolean.toString(result.replayed()))
                .cacheControl(CacheControl.noStore()).body(mapper.toResponse(result.link()));
    }

    @GetMapping("/{code}")
    public LinkResponse get(@PathVariable String code, @RequestParam(required = false) String fields) {
        var selected = mapper.selectedFields(fields);
        return mapper.toResponse(service.get(code), selected);
    }

    @GetMapping
    public LinkPageResponse list(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size, @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "createdAt,desc") String sort,
            @RequestParam(required = false) String fields) {
        var selected = mapper.selectedFields(fields);
        var result = service.list(page, size, q, sort);
        var pagination = new PaginationResponse(page, size, result.total(),
                (result.total() + size - 1) / size, ((long) page + 1) * size < result.total());
        return new LinkPageResponse(result.links().stream().map(link -> mapper.toResponse(link, selected)).toList(), pagination);
    }
}
