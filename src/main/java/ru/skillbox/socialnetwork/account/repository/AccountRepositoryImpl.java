package ru.skillbox.socialnetwork.account.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import ru.skillbox.socialnetwork.account.dto.AccountFilterDto;
import ru.skillbox.socialnetwork.account.entity.AccountEntity;

import java.util.List;
import java.util.UUID;

@Repository
public interface AccountRepositoryImpl extends AccountRepository {

    @Override
    default Page<AccountEntity> findByFilter(AccountFilterDto filter, Pageable pageable) {
        // Используем JPQL с параметрами
        return null; // Замени на реальную реализацию
    }

    @Override
    default List<AccountEntity> findAllById(List<UUID> ids) {
        return null; // Замени на реальную реализацию
    }

    @Override
    default List<AccountEntity> findByQuery(String query) {
        return null; // Замени на реальную реализацию
    }
}
