package ru.skillbox.socialnetwork.authentication.events;

import lombok.Builder;
import lombok.Data;
import lombok.extern.jackson.Jacksonized;
import ru.skillbox.socialnetwork.authentication.entities.user.RoleType;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@Jacksonized
public class NewUserRegisteredEvent {
    private UUID id;
    private String email;
    private String password;
    private String lastName;
    private String firstName;
    private Set<RoleType> roles;
}
