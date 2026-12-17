package io.github.janettrich.librarymanagement.user;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/members")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public void retrieveMembers() {

    }

    @PatchMapping("/{id}/status")
    public void changeMemberStatus() {

    }

    @GetMapping("/me")
    public void getProfile() {

    }


}
