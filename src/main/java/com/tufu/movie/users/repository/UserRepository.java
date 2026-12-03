package com.tufu.movie.users.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.tufu.movie.users.entity.User;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User>{
	
    @EntityGraph(attributePaths = "role")
    List<User> findByIsDeleteFalse();

    boolean existsByUsernameAndIsDeleteFalse(String username);

    boolean existsByEmailAndIsDeleteFalse(String email);

    boolean existsByRole_Id(Long roleId);

    @EntityGraph(attributePaths = {"role", "role.permissions"})
    Optional<User> findWithPermissionsByUsernameAndIsDeleteFalse(String username);

    @EntityGraph(attributePaths = {"role", "role.permissions"})
    Optional<User> findWithPermissionsByEmailIgnoreCaseAndIsDeleteFalse(String email);

    @EntityGraph(attributePaths = {"role", "role.permissions"})
    Optional<User> findWithPermissionsById(Long id);

    boolean existsByUsernameAndIsDeleteFalseAndIdNot(String username, Long id);

    boolean existsByEmailAndIsDeleteFalseAndIdNot(String email, Long id);

}
