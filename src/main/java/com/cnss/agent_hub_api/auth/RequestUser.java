package com.cnss.agent_hub_api.auth;

import com.cnss.agent_hub_api.user.UserDocument;

public record RequestUser(
        UserDocument user,
        boolean admin,
        boolean canCreatePartenariat,
        boolean canEditPartenariat,
        boolean canDeletePartenariat
) {
    public String id() {
        return user.getId();
    }

    public String companyName() {
        return user.getCompanyName() == null ? "" : user.getCompanyName().trim();
    }
}
