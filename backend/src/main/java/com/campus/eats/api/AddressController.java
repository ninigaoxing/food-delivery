package com.campus.eats.api;

import com.campus.eats.api.dto.AddressPayload;
import com.campus.eats.common.Result;
import com.campus.eats.domain.Address;
import com.campus.eats.service.AddressService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 收货地址接口（契约 §2.6）。 */
@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public Result<List<Address>> list() {
        return Result.ok(addressService.list());
    }

    @PostMapping
    public Result<Address> create(@RequestBody AddressPayload payload) {
        return Result.ok(addressService.create(payload));
    }

    @PutMapping("/{addressId}")
    public Result<Address> update(@PathVariable long addressId, @RequestBody AddressPayload payload) {
        return Result.ok(addressService.update(addressId, payload));
    }

    @DeleteMapping("/{addressId}")
    public Result<Map<String, Boolean>> delete(@PathVariable long addressId) {
        return Result.ok(addressService.delete(addressId));
    }

    @PutMapping("/{addressId}/default")
    public Result<Address> setDefault(@PathVariable long addressId) {
        return Result.ok(addressService.setDefault(addressId));
    }
}
