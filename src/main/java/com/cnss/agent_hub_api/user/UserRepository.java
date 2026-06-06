package com.cnss.agent_hub_api.user;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends MongoRepository<UserDocument, String> {
    Optional<UserDocument> findByEmail(String email);
    long countByCompanyName(String companyName);
    List<UserDocument> findByCompanyName(String companyName);
}
