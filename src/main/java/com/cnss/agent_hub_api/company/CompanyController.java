package com.cnss.agent_hub_api.company;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;

    @GetMapping
    public List<CompanyDto> getAllCompanies() {
        return companyService.getAllCompanies();
    }

    @GetMapping("/{id}")
    public CompanyDto getCompanyById(@PathVariable("id") String id) {
        return companyService.getById(id);
    }

    @PostMapping
    public ResponseEntity<CompanyDto> createCompany(@RequestBody Map<String, String> body) {
        CompanyDto created = companyService.createCompany(body == null ? null : body.get("name"));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{id}")
    public CompanyDto updateCompany(
            @PathVariable("id") String id,
            @RequestBody Map<String, String> body
    ) {
        return companyService.updateCompany(id, body == null ? null : body.get("name"));
    }

    @PutMapping("/{id}/users")
    public Map<String, Object> assignUsersToCompany(
            @PathVariable("id") String id,
            @RequestBody Map<String, List<String>> body
    ) {
        List<String> userIds = body == null ? List.of() : body.getOrDefault("userIds", List.of());
        return companyService.assignCompanyUsers(id, userIds);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }
}
