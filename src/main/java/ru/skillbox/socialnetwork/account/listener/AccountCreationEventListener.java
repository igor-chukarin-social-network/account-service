package ru.skillbox.socialnetwork.account.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.skillbox.socialnetwork.account.service.AccountService;
import ru.skillbox.socialnetwork.authentication.events.NewUserRegisteredEvent;

@Component
@Slf4j
@RequiredArgsConstructor
public class AccountCreationEventListener {

    private final AccountService accountService;

    @KafkaListener(
            topics = "user-topic",               // Точно как в mc-authentication
            groupId = "mc-account-group"         // Группа потребителей
    )
    public void handleNewUserRegistration(NewUserRegisteredEvent event) {
        log.info("📥 Получено событие о регистрации нового пользователя: email={}, id={}",
                event.getEmail(), event.getId());

        try {
            accountService.createAccountFromEvent(event);
            log.info("✅ Аккаунт успешно создан для пользователя: {}", event.getEmail());
        } catch (Exception e) {
            log.error("❌ Ошибка при обработке события для пользователя: {}",
                    event.getEmail(), e);
            throw e; // Kafka повторит доставку
        }
    }
}