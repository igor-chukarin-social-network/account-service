package ru.skillbox.socialnetwork.account.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.skillbox.socialnetwork.account.entity.AccountEntity;
import java.util.Optional;
import java.util.UUID;

import java.util.List;


@Repository
public interface AccountRepository extends JpaRepository<AccountEntity, UUID> {

    Optional<AccountEntity> findByEmail(String email);
    List<AccountEntity> findByIdIn(List<UUID> ids);

    // Поиск по строке
    @Query("SELECT a FROM AccountEntity a WHERE " +
            "LOWER(a.email) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(a.firstName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(a.lastName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(a.city) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<AccountEntity> findByQuery(@Param("query") String query);

    // Поиск по фильтру
    @Query("SELECT a FROM AccountEntity a WHERE " +
            "(:ids IS NULL OR a.id IN :ids) AND " +
            "(:email IS NULL OR LOWER(a.email) LIKE LOWER(CONCAT('%', :email, '%'))) AND " +
            "(:firstName IS NULL OR LOWER(a.firstName) LIKE LOWER(CONCAT('%', :firstName, '%'))) AND " +
            "(:lastName IS NULL OR LOWER(a.lastName) LIKE LOWER(CONCAT('%', :lastName, '%'))) AND " +
            "(:city IS NULL OR LOWER(a.city) LIKE LOWER(CONCAT('%', :city, '%'))) AND " +
            "(:country IS NULL OR LOWER(a.country) LIKE LOWER(CONCAT('%', :country, '%'))) AND " +
            "(:isBlocked IS NULL OR a.isBlocked = :isBlocked) AND " +
            "(:isDeleted IS NULL OR a.isDeleted = :isDeleted)")
    Page<AccountEntity> searchByFilter(
            @Param("ids") List<UUID> ids,
            @Param("email") String email,
            @Param("firstName") String firstName,
            @Param("lastName") String lastName,
            @Param("city") String city,
            @Param("country") String country,
            @Param("isBlocked") Boolean isBlocked,
            @Param("isDeleted") Boolean isDeleted,
            Pageable pageable
    );

    // Получить все ID
    @Query("SELECT a.id FROM AccountEntity a")
    List<UUID> findAllIds();
}