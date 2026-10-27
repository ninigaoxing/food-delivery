package com.campus.eats.service;

import com.campus.eats.api.dto.AddressPayload;
import com.campus.eats.constant.ErrorCode;
import com.campus.eats.domain.Address;
import com.campus.eats.exception.BizException;
import com.campus.eats.repository.AddressRepository;
import com.campus.eats.support.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** 收货地址（契约 §2.6）：默认地址全局唯一。 */
@Service
public class AddressService {

    private static final Pattern PHONE = Pattern.compile("^1\\d{10}$");

    private final AddressRepository addressRepository;
    private final CurrentUser currentUser;

    public AddressService(AddressRepository addressRepository, CurrentUser currentUser) {
        this.addressRepository = addressRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<Address> list() {
        return addressRepository.findByUserIdOrderByIdAsc(currentUser.id()).stream()
                .sorted(Comparator.comparing((Address address) -> !Boolean.TRUE.equals(address.getIsDefault()))
                        .thenComparing(Address::getId))
                .toList();
    }

    @Transactional
    public Address create(AddressPayload payload) {
        validate(payload, true);
        Address address = new Address();
        address.setUserId(currentUser.id());
        address.setReceiver(payload.receiver());
        address.setPhone(payload.phone());
        address.setCampus(payload.campus() == null ? "" : payload.campus());
        address.setBuilding(payload.building());
        address.setDetail(payload.detail());
        address.setTag(payload.tag() == null || payload.tag().isBlank() ? "其他" : payload.tag());
        boolean isDefault = Boolean.TRUE.equals(payload.isDefault()) || list().isEmpty();
        address.setIsDefault(isDefault);
        if (isDefault) {
            clearDefault(null);
        }
        return addressRepository.save(address);
    }

    @Transactional
    public Address update(long addressId, AddressPayload payload) {
        Address address = findOwned(addressId);
        if (payload.phone() != null && !PHONE.matcher(payload.phone()).matches()) {
            throw BizException.of(ErrorCode.PHONE_INVALID, "请输入正确的手机号");
        }
        if (payload.receiver() != null) {
            address.setReceiver(payload.receiver());
        }
        if (payload.phone() != null) {
            address.setPhone(payload.phone());
        }
        if (payload.campus() != null) {
            address.setCampus(payload.campus());
        }
        if (payload.building() != null) {
            address.setBuilding(payload.building());
        }
        if (payload.detail() != null) {
            address.setDetail(payload.detail());
        }
        if (payload.tag() != null) {
            address.setTag(payload.tag());
        }
        if (Boolean.TRUE.equals(payload.isDefault())) {
            clearDefault(addressId);
            address.setIsDefault(true);
        }
        return addressRepository.save(address);
    }

    @Transactional
    public Map<String, Boolean> delete(long addressId) {
        Address address = findOwned(addressId);
        boolean wasDefault = Boolean.TRUE.equals(address.getIsDefault());
        addressRepository.delete(address);
        if (wasDefault) {
            List<Address> rest = list();
            if (!rest.isEmpty()) {
                Address first = rest.get(0);
                first.setIsDefault(true);
                addressRepository.save(first);
            }
        }
        return Map.of("success", true);
    }

    @Transactional
    public Address setDefault(long addressId) {
        Address address = findOwned(addressId);
        clearDefault(addressId);
        address.setIsDefault(true);
        return addressRepository.save(address);
    }

    private void clearDefault(Long keepId) {
        List<Address> all = addressRepository.findByUserIdOrderByIdAsc(currentUser.id());
        for (Address item : all) {
            if (keepId != null && item.getId().equals(keepId)) {
                continue;
            }
            if (Boolean.TRUE.equals(item.getIsDefault())) {
                item.setIsDefault(false);
                addressRepository.save(item);
            }
        }
    }

    private Address findOwned(long addressId) {
        return addressRepository.findByIdAndUserId(addressId, currentUser.id())
                .orElseThrow(() -> BizException.of(ErrorCode.PARAM_INVALID, "地址不存在"));
    }

    private void validate(AddressPayload payload, boolean strict) {
        String phone = payload.phone() == null ? "" : payload.phone();
        if (!PHONE.matcher(phone).matches()) {
            throw BizException.of(ErrorCode.PHONE_INVALID, "请输入正确的手机号");
        }
        if (strict && (isBlank(payload.receiver()) || isBlank(payload.building()) || isBlank(payload.detail()))) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "请填写完整的收货信息");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
