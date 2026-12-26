package com.edumanage.web;

import com.edumanage.dao.AuditDAO;
import com.edumanage.model.AuditEntry;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
@PreAuthorize("hasRole('ADMINISTRATEUR')")
public class AuditController {
    private final AuditDAO audit = new AuditDAO();

    @GetMapping
    public List<AuditEntry> recent(@RequestParam(defaultValue = "") String q) throws Exception {
        return audit.recent(q);
    }
}
