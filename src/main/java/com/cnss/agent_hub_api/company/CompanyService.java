package com.cnss.agent_hub_api.company;


import lombok.RequiredArgsConstructor;
import com.cnss.agent_hub_api.user.UserDocument;
import com.cnss.agent_hub_api.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final CompanyMapper companyMapper;
    private final UserRepository userRepository;

    public List<CompanyDto> getAllCompanies() {
        List<Company> companies = companyRepository.findAll();
        return companies.stream()
                .map(c -> companyMapper.entityToDto(c, userRepository.countByCompanyName(c.getName())))
                .toList();
    }

    public CompanyDto getById(String id) {
        return companyRepository.findById(id)
                .map(c -> companyMapper.entityToDto(c, userRepository.countByCompanyName(c.getName())))
                .orElseThrow(() -> new RuntimeException("Company not found with id: " + id));
    }

    public CompanyDto createCompany(String rawName) {
        String name = sanitizeName(rawName);
        companyRepository.findByNameIgnoreCase(name).ifPresent(existing -> {
            throw new IllegalArgumentException("Cette entreprise existe deja.");
        });

        String now = Instant.now().toString();
        Company company = new Company();
        company.setName(name);
        company.setCreatedAt(now);
        company.setUpdatedAt(now);
        Company saved = companyRepository.save(company);
        return companyMapper.entityToDto(saved, 0);
    }

    public CompanyDto updateCompany(String id, String rawName) {
        String name = sanitizeName(rawName);
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Company not found with id: " + id));

        companyRepository.findByNameIgnoreCase(name).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new IllegalArgumentException("Cette entreprise existe deja.");
            }
        });

        String previousName = company.getName();
        company.setName(name);
        company.setUpdatedAt(Instant.now().toString());
        Company updated = companyRepository.save(company);

        // Keep users aligned when company label changes.
        if (!previousName.equals(name)) {
            List<UserDocument> users = userRepository.findByCompanyName(previousName);
            for (UserDocument user : users) {
                user.setCompanyName(name);
            }
            userRepository.saveAll(users);
        }

        return companyMapper.entityToDto(updated, userRepository.countByCompanyName(name));
    }

    public Map<String, Object> assignCompanyUsers(String companyId, List<String> userIds) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new RuntimeException("Company not found with id: " + companyId));

        Set<String> targetIds = Set.copyOf(userIds == null ? List.of() : userIds);
        List<UserDocument> allUsers = userRepository.findAll();
        long changed = 0;

        for (UserDocument user : allUsers) {
            boolean shouldBelongToCompany = targetIds.contains(user.getId());
            boolean currentlyInCompany = company.getName().equals(user.getCompanyName());

            if (shouldBelongToCompany && !currentlyInCompany) {
                user.setCompanyId(company.getId());
                user.setCompanyName(company.getName());
                changed++;
            } else if (!shouldBelongToCompany && currentlyInCompany) {
                user.setCompanyId(null);
                user.setCompanyName(null);
                changed++;
            } else {
                continue;
            }
            userRepository.save(user);
        }

        return Map.of("ok", true, "count", changed);
    }

    private String sanitizeName(String rawName) {
        if (rawName == null) throw new IllegalArgumentException("Nom entreprise obligatoire.");
        String name = rawName.trim();
        if (!StringUtils.hasText(name)) {
            throw new IllegalArgumentException("Nom entreprise obligatoire.");
        }
        return name;
    }
}
