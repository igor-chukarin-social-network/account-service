package ru.skillbox.socialnetwork.account.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.skillbox.socialnetwork.account.dto.AccountFilterDto;
import ru.skillbox.socialnetwork.account.entity.AccountEntity;

import java.util.List;
import java.util.UUID;

@Repository
public interface AccountRepository extends JpaRepository<AccountEntity, UUID> {
    Page<AccountEntity> findByFilter(AccountFilterDto filter, Pageable pageable);

    List<AccountEntity> findAllById(List<UUID> ids);

    List<AccountEntity> findByQuery(String query);

    @Query("SELECT a FROM AccountEntity a WHERE " +
            "(:email IS NULL OR LOWER(a.email) LIKE LOWER(CONCAT('%', :email, '%'))) AND " +
            "(:firstName IS NULL OR LOWER(a.firstName) LIKE LOWER(CONCAT('%', :firstName, '%'))) AND " +
            "(:lastName IS NULL OR LOWER(a.lastName) LIKE LOWER(CONCAT('%', :lastName, '%'))) AND " +
            "(:city IS NULL OR LOWER(a.city) LIKE LOWER(CONCAT('%', :city, '%'))) AND " +
            "(:isBlocked IS NULL OR a.isBlocked = :isBlocked)")
    Page<AccountEntity> searchByFilter(
            @Param("email") String email,
            @Param("firstName") String firstName,
            @Param("lastName") String lastName,
            @Param("city") String city,
            @Param("isBlocked") Boolean isBlocked,
            Pageable pageable
    );

    @Query("SELECT a FROM AccountEntity a WHERE " +
            "LOWER(a.email) LIKE :query OR " +
            "LOWER(a.firstName) LIKE :query OR " +
            "LOWER(a.lastName) LIKE :query OR " +
            "LOWER(a.city) LIKE :query")
    List<AccountEntity> searchByQuery(@Param("query") String query);

    @Query("SELECT a.id FROM AccountEntity a")
    List<UUID> findAllIds();
}
