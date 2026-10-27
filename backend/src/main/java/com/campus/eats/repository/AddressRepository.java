package com.campus.eats.repository;

import com.campus.eats.common.BaseRepository;
import com.campus.eats.domain.Address;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends BaseRepository<Address> {

    List<Address> findByUserIdOrderByIdAsc(Long userId);

    Optional<Address> findByIdAndUserId(Long id, Long userId);
}
