package com.campus.lostfound.report.service;

import com.campus.lostfound.report.dto.DictionaryEntry;
import com.campus.lostfound.report.dto.DictionaryRequest;
import com.campus.lostfound.report.model.DictionaryType;
import com.campus.lostfound.report.repository.DictionaryRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DictionaryService {
    private final DictionaryRepository dictionaries;

    public DictionaryService(DictionaryRepository dictionaries) {
        this.dictionaries = dictionaries;
    }

    public List<DictionaryEntry> list(DictionaryType type, boolean includeDisabled) {
        List<DictionaryEntry> entries = dictionaries.list(type);
        if (includeDisabled) return entries;
        Map<Long, DictionaryEntry> byId =
                entries.stream()
                        .collect(Collectors.toMap(DictionaryEntry::id, Function.identity()));
        return entries.stream().filter(entry -> active(entry, byId)).toList();
    }

    public void requireActive(long id, DictionaryType type) {
        if (list(type, false).stream().noneMatch(entry -> entry.id() == id))
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "请选择有效的" + (type == DictionaryType.CATEGORY ? "物品类别" : "地点"));
    }

    public List<Long> locationDescendants(long id) {
        List<DictionaryEntry> locations = dictionaries.list(DictionaryType.LOCATION);
        var ids = new HashSet<Long>();
        ids.add(id);
        boolean changed;
        do {
            changed = false;
            for (DictionaryEntry location : locations) {
                if (location.parentId() != null && ids.contains(location.parentId())) {
                    changed |= ids.add(location.id());
                }
            }
        } while (changed);
        return List.copyOf(ids);
    }

    private boolean active(DictionaryEntry entry, Map<Long, DictionaryEntry> byId) {
        var visited = new HashSet<Long>();
        while (entry != null) {
            if (!entry.enabled() || !visited.add(entry.id())) return false;
            if (entry.parentId() == null) return true;
            entry = byId.get(entry.parentId());
        }
        return false;
    }

    @Transactional
    public void save(DictionaryType type, Long id, DictionaryRequest request) {
        dictionaries.lockType(type);
        if (id != null && get(id).type() != type)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "字典类型不匹配");
        Long parentId = request.parentId();
        if (type == DictionaryType.CATEGORY && parentId != null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "物品类别暂不支持子类别");
        Long ancestor = parentId;
        var visited = new HashSet<Long>();
        while (ancestor != null) {
            if (ancestor.equals(id) || !visited.add(ancestor))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "地点层级不能形成循环");
            DictionaryEntry parent = get(ancestor);
            if (parent.type() != type)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "上级地点无效");
            ancestor = parent.parentId();
        }
        String name = request.name().strip();
        if (dictionaries.nameExists(type, name, parentId, id))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "同级字典名称已存在");
        if (id == null) dictionaries.create(type, name, parentId, request.enabled());
        else dictionaries.update(id, name, parentId, request.enabled());
    }

    private DictionaryEntry get(long id) {
        return dictionaries
                .find(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "字典记录不存在"));
    }
}
