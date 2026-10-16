package com.example.vprofile.successstories;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

@Service
public class SuccessStoryService {

    private static final Set<String> EDITABLE_FIELDS = Set.of("name", "inst", "role", "company", "initials");

    @Autowired
    private SuccessStoryRepository successStoryRepository;

    @PostConstruct
    public void seedIfEmpty() {
        if (successStoryRepository.count() > 0) {
            return;
        }
        List<SuccessStory> seed = Arrays.asList(
                build("Agnes Dominic", "BBA, Krea University", "Strategy Associate", "PE-Backed Firm, Bangalore", "AD"),
                build("Aarya Agarwal", "BBA, Krea University", "Strategy Associate", "PE-Backed Firm, Bangalore", "AA"),
                build("Navneeth Krishnan", "MBA, Amrita Vishwa Vidyapeetham", "Brand Executive", "Wipro Consumer Care", "NK"),
                build("Roshini P", "MBA, Krea University", "HR Associate", "MUFG", "RP"),
                build("Hamsini K", "BBA, Krea University", "Customer Growth Specialist", "SurveySparrow", "HK"),
                build("Sushruthan", "MBA, Amrita Vishwa Vidyapeetham", "IT Global Sales Associate", "Multicoreware", "S")
        );
        successStoryRepository.saveAll(seed);
    }

    private SuccessStory build(String name, String inst, String role, String company, String initials) {
        SuccessStory s = new SuccessStory();
        s.setName(name);
        s.setInst(inst);
        s.setRole(role);
        s.setCompany(company);
        s.setInitials(initials);
        return s;
    }

    public List<SuccessStory> getAll() {
        return successStoryRepository.findAllByOrderByIdAsc();
    }

    public SuccessStory add(SuccessStory story) {
        story.setId(null);
        return successStoryRepository.save(story);
    }

    public SuccessStory updateField(Long id, String field, String value) {
        if (!EDITABLE_FIELDS.contains(field)) {
            throw new IllegalArgumentException("Unknown field: " + field);
        }
        SuccessStory s = successStoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Success story not found: " + id));
        switch (field) {
            case "name" -> s.setName(value);
            case "inst" -> s.setInst(value);
            case "role" -> s.setRole(value);
            case "company" -> s.setCompany(value);
            case "initials" -> s.setInitials(value);
            default -> throw new IllegalArgumentException("Unknown field: " + field);
        }
        return successStoryRepository.save(s);
    }

    public void delete(Long id) {
        successStoryRepository.deleteById(id);
    }
}
