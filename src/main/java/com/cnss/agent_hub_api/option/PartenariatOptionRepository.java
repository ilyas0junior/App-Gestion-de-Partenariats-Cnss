package com.cnss.agent_hub_api.option;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface PartenariatOptionRepository extends MongoRepository<PartenariatOptionDocument, String> {
    List<PartenariatOptionDocument> findByCategoryAndValue(String category, String value);
}
