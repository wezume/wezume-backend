package com.example.vprofile.partners;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.vprofile.uploads.TrustImageStorage;

import jakarta.annotation.PostConstruct;

@Service
public class PartnerService {

    private static final String ASSET_DIR = "/assets/homepage-trust-sections/";
    private static final Set<String> EDITABLE_FIELDS = Set.of("name", "logoUrl", "label");

    @Autowired
    private PartnerRepository partnerRepository;

    @PostConstruct
    public void seedIfEmpty() {
        if (partnerRepository.count() > 0) {
            return;
        }
        List<Partner> colleges = Arrays.asList(
                college("Krea University", null, "krea-university.png", false),
                college("REVA University", null, "reva-university.png", false),
                college("Madras Christian College", "MCC Boyd", "madras-christian-college.png", true),
                college("M.O.P Vaishnav College for Women", "MOP Vaishnav", "m-o-p-vaishnav-college-for-women.png", true),
                college("Jansons School of Business", null, "jansons-school-of-business.png", false),
                college("Saveetha Institute of Medical and Technical Sciences", null, "saveetha-institute-of-medical-and-technical-sciences.png", false),
                college("DBS Global University", null, "dbs-global-university.png", false),
                college("Amrita Vishwa Vidyapeetham", null, "amrita-vishwa-vidyapeetham.png", false),
                college("Asan Memorial College of Engineering & Technology", null, "asan-memorial-college-of-engineering-and-technology.jpg", false)
        );
        List<Partner> companies = Arrays.asList(
                company("Wipro", "wipro.png"),
                company("Larsen & Toubro", "larsen-and-toubro.png"),
                company("L&T-SuFin", "l-and-t-sufin.svg"),
                company("SurveySparrow", "surveysparrow.png"),
                company("MUFG", "mufg.png"),
                company("Itus Capital", "itus-capital.png"),
                company("Mesa School of Business", "mesa-school-of-business.png"),
                company("Infosys", "infosys.png"),
                company("TCS", "tata-consultancy-services.png"),
                company("HCLTech", "hcltech.png"),
                company("Deloitte", "deloitte.png"),
                company("Accenture", "accenture.png"),
                company("Cognizant", "cognizant.png"),
                company("Amazon", "amazon.png"),
                company("Goldman Sachs", "goldman-sachs.png"),
                company("HDFC Bank", "hdfc-bank.png"),
                company("ICICI Bank", "icici-bank.png")
        );
        partnerRepository.saveAll(colleges);
        partnerRepository.saveAll(companies);
    }

    private Partner college(String name, String label, String logoFile, boolean wide) {
        Partner p = new Partner();
        p.setType(PartnerType.COLLEGE);
        p.setName(name);
        p.setLabel(label);
        p.setLogoUrl(ASSET_DIR + logoFile);
        p.setWide(wide);
        return p;
    }

    private Partner company(String name, String logoFile) {
        Partner p = new Partner();
        p.setType(PartnerType.COMPANY);
        p.setName(name);
        p.setLogoUrl(ASSET_DIR + logoFile);
        return p;
    }

    public List<Partner> getByType(PartnerType type) {
        return partnerRepository.findAllByTypeOrderByIdAsc(type);
    }

    public Partner add(Partner partner) {
        partner.setId(null);
        return partnerRepository.save(partner);
    }

    public Partner updateField(Long id, String field, String value) {
        if (!EDITABLE_FIELDS.contains(field)) {
            throw new IllegalArgumentException("Unknown field: " + field);
        }
        Partner p = partnerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Partner not found: " + id));
        switch (field) {
            case "name" -> p.setName(value);
            case "logoUrl" -> p.setLogoUrl(value);
            case "label" -> p.setLabel(value);
            default -> throw new IllegalArgumentException("Unknown field: " + field);
        }
        return partnerRepository.save(p);
    }

    public void delete(Long id) {
        partnerRepository.findById(id).ifPresent(p -> TrustImageStorage.deleteIfOwned(p.getLogoUrl()));
        partnerRepository.deleteById(id);
    }
}
