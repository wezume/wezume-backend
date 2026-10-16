package com.example.vprofile.workshops;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.vprofile.uploads.TrustImageStorage;

import jakarta.annotation.PostConstruct;

@Service
public class WorkshopService {

    private static final String ASSET_DIR = "/assets/homepage-trust-sections/";
    private static final Set<String> EDITABLE_FIELDS = Set.of("title", "subtitle", "loc", "photoUrl", "alt");

    @Autowired
    private WorkshopRepository workshopRepository;

    @PostConstruct
    public void seedIfEmpty() {
        if (workshopRepository.count() > 0) {
            return;
        }
        List<Workshop> seed = Arrays.asList(
                build("Video Resume Workshop", "MOP Vaishnav College", "Chennai", "video-resume-workshop-at-mop-vaishnav-college.jpg", "Video resume workshop at MOP Vaishnav College"),
                build("Interactive Workshop", "Saveetha", "Chennai", "workshop-at-saveetha.jpg", "Workshop at Saveetha"),
                build("Interactive Workshop", "Jansons", "Coimbatore", "workshop-at-jansons.jpg", "Workshop at Jansons"),
                build("NHRD Event", "500+ attendance", "Bengaluru", "nhrd-event.jpg", "NHRD event"),
                build("Campus Workshop", "Reva University", "Bengaluru", "workshop-at-reva-university.jpg", "Workshop at Reva University"),
                build("Synergize '25", "Conference keynote", "Conference", "synergize-25-conference.png", "Synergize 25 conference"),
                build("Bridge '25", "ICT Academy", "Bengaluru", "bridge-25-ict-academy.jpg", "Bridge 25, ICT Academy")
        );
        workshopRepository.saveAll(seed);
    }

    private Workshop build(String title, String subtitle, String loc, String photoFile, String alt) {
        Workshop w = new Workshop();
        w.setTitle(title);
        w.setSubtitle(subtitle);
        w.setLoc(loc);
        w.setPhotoUrl(ASSET_DIR + photoFile);
        w.setAlt(alt);
        return w;
    }

    public List<Workshop> getAll() {
        return workshopRepository.findAllByOrderByIdAsc();
    }

    public Workshop add(Workshop workshop) {
        workshop.setId(null);
        return workshopRepository.save(workshop);
    }

    public Workshop updateField(Long id, String field, String value) {
        if (!EDITABLE_FIELDS.contains(field)) {
            throw new IllegalArgumentException("Unknown field: " + field);
        }
        Workshop w = workshopRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Workshop not found: " + id));
        switch (field) {
            case "title" -> w.setTitle(value);
            case "subtitle" -> w.setSubtitle(value);
            case "loc" -> w.setLoc(value);
            case "photoUrl" -> w.setPhotoUrl(value);
            case "alt" -> w.setAlt(value);
            default -> throw new IllegalArgumentException("Unknown field: " + field);
        }
        return workshopRepository.save(w);
    }

    public void delete(Long id) {
        workshopRepository.findById(id).ifPresent(w -> TrustImageStorage.deleteIfOwned(w.getPhotoUrl()));
        workshopRepository.deleteById(id);
    }
}
