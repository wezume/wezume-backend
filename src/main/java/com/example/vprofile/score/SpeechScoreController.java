package com.example.vprofile.score;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/scores")
public class SpeechScoreController {

    private final SpeechScoreService service;

    @Autowired
    private ScoreAccess scoreAccess;


    public SpeechScoreController(SpeechScoreService service) {
        this.service = service;
    }

    @PostMapping
    public SpeechScore save(@RequestBody SpeechScore score) {
        return service.saveScore(score);
    }

    @GetMapping("/video/{videoId}")
    public SpeechScore getByVideoId(@PathVariable Long videoId) {
        if (!scoreAccess.canView(videoId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "AI scores are available to recruiters only.");
        }
        return service.getScoreByVideoId(videoId);  
    }

}

