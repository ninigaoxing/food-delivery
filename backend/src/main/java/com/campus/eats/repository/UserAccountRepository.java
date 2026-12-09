package com.campus.eats.repository;

import com.campus.eats.common.BaseRepository;
import com.campus.eats.domain.UserAccount;

import java.util.Optional;

public interface UserAccountRepository extends BaseRepository<UserAccount> {

    /** 登录用：按账号查用户。 */
    Optional<UserAccount> findByUsername(String username);
}
