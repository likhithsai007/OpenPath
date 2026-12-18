package com.openpath.controller;

import com.openpath.dto.bookmark.BookmarkResponse;
import com.openpath.service.BookmarkService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
public class ResourceBookmarkController {
    private final BookmarkService service;
    @PostMapping("/{resourceId}/bookmarks")
    public ResponseEntity<BookmarkResponse> add(@PathVariable Long resourceId) { return ResponseEntity.status(HttpStatus.CREATED).body(service.add(resourceId)); }
    @DeleteMapping("/{resourceId}/bookmarks")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long resourceId) { service.remove(resourceId); }
}
