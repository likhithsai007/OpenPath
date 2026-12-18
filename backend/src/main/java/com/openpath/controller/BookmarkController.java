package com.openpath.controller;

import com.openpath.dto.bookmark.BookmarkResponse;
import com.openpath.service.BookmarkService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookmarks")
@RequiredArgsConstructor
public class BookmarkController {
    private final BookmarkService service;
    @GetMapping public Page<BookmarkResponse> list(@PageableDefault(size = 20, sort = "createdAt") Pageable pageable) { return service.list(pageable); }
    @PostMapping("/resources/{resourceId}") public ResponseEntity<BookmarkResponse> add(@PathVariable Long resourceId) { return ResponseEntity.status(HttpStatus.CREATED).body(service.add(resourceId)); }
    @DeleteMapping("/resources/{resourceId}") @ResponseStatus(HttpStatus.NO_CONTENT) public void remove(@PathVariable Long resourceId) { service.remove(resourceId); }
}
