package com.campus.lostfound.report.controller;

import com.campus.lostfound.report.dto.DictionaryEntry;
import com.campus.lostfound.report.dto.DictionaryRequest;
import com.campus.lostfound.report.model.DictionaryType;
import com.campus.lostfound.report.service.DictionaryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
public class DictionaryController {
    private final DictionaryService dictionaries;

    public DictionaryController(DictionaryService dictionaries) {
        this.dictionaries = dictionaries;
    }

    @GetMapping("/api/dictionaries/{type}")
    public List<DictionaryEntry> list(@PathVariable DictionaryType type) {
        return dictionaries.list(type, false);
    }

    @GetMapping("/api/admin/dictionaries/{type}")
    public List<DictionaryEntry> adminList(@PathVariable DictionaryType type) {
        return dictionaries.list(type, true);
    }

    @PostMapping("/api/admin/dictionaries/{type}")
    public void create(
            @PathVariable DictionaryType type, @Valid @RequestBody DictionaryRequest body) {
        dictionaries.save(type, null, body);
    }

    @PutMapping("/api/admin/dictionaries/{type}/{id}")
    public void update(
            @PathVariable DictionaryType type,
            @PathVariable long id,
            @Valid @RequestBody DictionaryRequest body) {
        dictionaries.save(type, id, body);
    }
}
