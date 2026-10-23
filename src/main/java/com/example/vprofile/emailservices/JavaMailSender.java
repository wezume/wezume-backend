package com.example.vprofile.emailservices; // It's good practice to have a 'controller' package

import java.util.Date; // Import the UserType enum
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.view.RedirectView;

import com.example.vprofile.emailservices.VerificationToken.UserType;
import com.example.vprofile.logincredentials.User;
import com.example.vprofile.logincredentials.UserService;
import com.example.vprofile.placementLogin.PlacementLogin;
import com.example.vprofile.placementLogin.PlacementService;

@Controller
@RequestMapping("/api")
public class JavaMailSender { // Renamed from JavaMailSender for clarity

    @Autowired
    private VerificationTokenService tokenService;

    @Autowired
    private UserService userService;

    @Autowired
    private PlacementService placementService;

    @Value("${app.web-login-url:https://wezume.com/login}")
    private String webLoginUrl;

    @GetMapping("/verify-email")
    public RedirectView verifyUserEmail(@RequestParam("token") String token) {
        VerificationToken verificationToken = tokenService.getVerificationToken(token);

        // 1. Check if token exists and is for the correct user type
        if (verificationToken == null || verificationToken.getUserType() != UserType.USER) {
            return new RedirectView(webLoginUrl + "?verify_error=invalid");
        }

        // 2. Check if token is expired
        if (verificationToken.getExpiryDate().before(new Date())) {
            tokenService.deleteToken(verificationToken); // Clean up expired token
            return new RedirectView(webLoginUrl + "?verify_error=expired");
        }

        // 3. Fetch the user from the database using the ID from the token
        Optional<User> userOptional = userService.findById(verificationToken.getUserId());
        if (userOptional.isEmpty()) {
            tokenService.deleteToken(verificationToken);
            return new RedirectView(webLoginUrl + "?verify_error=invalid");
        }

        // 4. Activate the user. Token is NOT deleted immediately — email security
        // scanners auto-click links and would consume a single-use token before the
        // student clicks it. Letting the token expire naturally (24 h) means re-clicks
        // are safe: setEnabled(true) on an already-enabled user is a no-op.
        User user = userOptional.get();
        user.setEnabled(true);
        userService.saveUser(user);

        return new RedirectView(webLoginUrl + "?verified=1");
    }

    @GetMapping("/verify/placement/{token}")
    public RedirectView verifyPlacementEmail(@PathVariable String token) {
        VerificationToken verificationToken = tokenService.getVerificationToken(token);

        if (verificationToken == null || verificationToken.getUserType() != UserType.PLACEMENT) {
            return new RedirectView(webLoginUrl + "?verify_error=invalid");
        }

        if (verificationToken.getExpiryDate().before(new Date())) {
            tokenService.deleteToken(verificationToken);
            return new RedirectView(webLoginUrl + "?verify_error=expired");
        }

        Optional<PlacementLogin> placementOptional = placementService.findById(verificationToken.getPlacementLoginId());

        if (placementOptional.isEmpty()) {
            tokenService.deleteToken(verificationToken);
            return new RedirectView(webLoginUrl + "?verify_error=invalid");
        }

        PlacementLogin placementLogin = placementOptional.get();
        placementLogin.setEnabled(true);
        placementService.savePlacementLogin(placementLogin);

        return new RedirectView(webLoginUrl + "?verified=1");
    }
}
