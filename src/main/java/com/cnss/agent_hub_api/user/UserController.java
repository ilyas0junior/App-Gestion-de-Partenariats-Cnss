package com.cnss.agent_hub_api.user;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<Map<String, Object>> listUsers() {
        return userService.listUsers();
    }

    @GetMapping("/pending")
    public List<Map<String, Object>> listPendingUsers() {
        return userService.listPendingUsers();
    }

    @PostMapping
    public Map<String, Object> createUser(@RequestBody Map<String, Object> payload) {
        return userService.createUser(payload);
    }

    @PatchMapping("/{id}")
    public Map<String, Object> updateUser(@PathVariable("id") String id, @RequestBody Map<String, Object> payload) {
        return userService.updateUser(id, payload);
    }

    @PutMapping("/{id}/partenariats")
    public Map<String, Object> setUserPartenariats(@PathVariable("id") String id, @RequestBody Map<String, Object> payload) {
        Object ids = payload == null ? null : payload.get("partenariatIds");
        List<String> partenariatIds = ids instanceof List<?> list
                ? list.stream().map(String::valueOf).toList()
                : List.of();
        return userService.setUserPartenariats(id, partenariatIds);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> genericError(Exception ex) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("code", "internal_error");
        out.put("message", "Erreur serveur.");
        return ResponseEntity.status(500).body(out);
    }
}
