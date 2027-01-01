package com.alberto.paymentsystem.infra;

import com.alberto.paymentsystem.core.exception.ExternalServiceException;
import com.alberto.paymentsystem.core.exception.ResourceConflictException;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.keycloak.admin.client.CreatedResponseUtil;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class KeycloakService {

    private final Keycloak keycloak;

    @Value("${keycloak.realm}")
    private String realm;

    /**
     * Cria o usuário no Keycloak com credenciais definitivas em uma única chamada.
     *
     * @param username 
     * @param email 
     * @param fullName
     * @param password 
     * @return 
     */

    public String createUser(String username, String email, String fullName, String password){

        UsersResource usersResource = keycloak.realm(realm).users();

        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(password);
        credential.setTemporary(false);

        String trimmedName = fullName == null ? "" : fullName.trim();
        String firstName = trimmedName;
        String lastName = "";

        int firstSpaceIndex= trimmedName.indexOf(" ");

        if (firstSpaceIndex > 0){
            firstName = trimmedName.substring(0, firstSpaceIndex);
            lastName = trimmedName.substring(firstSpaceIndex + 1).trim();
        }

        UserRepresentation user = new UserRepresentation();
        user.setUsername(username);
        user.setEmail(email);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEnabled(true);
        user.setEmailVerified(false);
        user.setCredentials(List.of(credential));

        try (Response response = usersResource.create(user)){
            if (response.getStatus() == Response.Status.CREATED.getStatusCode()){
                return CreatedResponseUtil.getCreatedId(response);
            } else if (response.getStatus() == Response.Status.CONFLICT.getStatusCode()) {
                throw new ResourceConflictException("Não foi possível concluir o cadastro com os dados informados.");

            } else {
                throw new ExternalServiceException("Erro ao criar usuário no Keycloak. Status: "
                        + response.getStatus() + " - " + response.getStatusInfo());
            }

        }

    }

    /**
     * Remove o usuário no Keycloak (compensação SAGA em caso de falha no banco local).
     *
     * @param keycloakId identificador único do usuário no Keycloak
     */

    public void deleteUser(String keycloakId){

        try {
            keycloak.realm(realm).users().get(keycloakId).remove();
        } catch (Exception e) {
            throw new ExternalServiceException("Erro ao compensar/deletar usuário no Keycloak: " + e.getMessage(), e);

        }
    }
}
