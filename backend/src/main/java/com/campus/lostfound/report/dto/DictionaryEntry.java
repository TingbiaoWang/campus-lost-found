package com.campus.lostfound.report.dto;

import com.campus.lostfound.report.model.DictionaryType;

public record DictionaryEntry(
        long id, DictionaryType type, String name, Long parentId, boolean enabled) {}
