package com.cnss.agent_hub_api.company;

import org.springframework.stereotype.Component;

@Component
public class CompanyMapper {

    public CompanyDto entityToDto(Company company, long userCount) {
        CompanyDto dto = new CompanyDto();
        dto.setId(company.getId());
        dto.setName(company.getName());
        dto.setUserCount(userCount);
        dto.setCreatedAt(company.getCreatedAt());
        dto.setUpdatedAt(company.getUpdatedAt());
        return dto;
    }
}
