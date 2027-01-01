package com.alberto.paymentsystem.auth.service;

import com.alberto.paymentsystem.auth.DTO.RegisterUserRequest;
import com.alberto.paymentsystem.auth.DTO.UserResponse;
import com.alberto.paymentsystem.auth.model.User;
import com.alberto.paymentsystem.auth.model.UserStatus;
import com.alberto.paymentsystem.auth.model.Wallet;
import com.alberto.paymentsystem.auth.repository.UserRepository;
import com.alberto.paymentsystem.auth.repository.WalletRepository;
import com.alberto.paymentsystem.core.exception.BusinessException;
import com.alberto.paymentsystem.core.exception.ResourceConflictException;
import com.alberto.paymentsystem.infra.KeycloakService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneOffset;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private static final String DEFAULT_CURRENCY = "USD";

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final KeycloakService keycloakService;
    private final TransactionTemplate transactionTemplate;


    public UserResponse register(RegisterUserRequest request) {

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        String normalizedDocument = request.documentNumber().replaceAll("\\D", "");
        String normalizedFullName = request.fullName().trim().replaceAll("\\s+", " ");

        if (normalizedFullName.length() < 3) {
            throw new BusinessException("Nome completo inválido.");
        }

        if (normalizedDocument.length() < 6 || normalizedDocument.length() > 20) {
            throw new BusinessException("Documento inválido.");
        }

        if (Period.between(request.birthDate(), LocalDate.now(ZoneOffset.UTC)).getYears() < 18){
            throw new BusinessException("É necessário ter pelo menos 18 anos para abrir conta.");
        }

        if (userRepository.existsByEmail(normalizedEmail) || userRepository.existsByDocumentNumber(normalizedDocument)){
            throw new ResourceConflictException("Não foi possível concluir o cadastro com os dados informados.");
        }

        String keycloakId = null;

        try {
            keycloakId = keycloakService.createUser(
                    normalizedEmail,
                    normalizedEmail,
                    normalizedFullName,
                    request.password()
            );

            final String finalKeycloakId = keycloakId;
            User savedUser = transactionTemplate.execute(status -> {
                User user = new User();
                user.setKeycloakId(finalKeycloakId);
                user.setEmail(normalizedEmail);
                user.setFullName(normalizedFullName);
                user.setDocumentNumber(normalizedDocument);
                user.setBirthDate(request.birthDate());
                user.setUserStatus(UserStatus.PENDING_KYC);

                User persisted = userRepository.save(user);
                walletRepository.save(new Wallet(persisted, DEFAULT_CURRENCY));
                return persisted;
            });

            return new UserResponse(
                    savedUser.getId(),
                    savedUser.getFullName(),
                    savedUser.getEmail(),
                    savedUser.getDocumentNumber(),
                    savedUser.getUserStatus(),
                    savedUser.getCreatedAt()
            );
        } catch (Exception ex) {
            if (keycloakId != null) {
                log.warn("Rollback no Keycloak acionado devido a falha na persistência local para ID: {}", keycloakId);
                try {
                    keycloakService.deleteUser(keycloakId);
                } catch (Exception sagaEx) {
                    log.error("Falha crítica ao compensar usuário no Keycloak [ID: {}]", keycloakId, sagaEx);
                }
            }
            throw ex;
        }
    }
}
