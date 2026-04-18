package com.gdb.services;

import java.util.HashMap;
import java.util.Map;
import com.gdb.dtos.OpenAccountDTO;

/**
 * AccountServiceImplFactory
 * Factory for creating/retrieving the specific account service implementation.
 */
public class AccountServiceImplFactory {
    // Maps the type of DTO to the specific service strategy for that DTO
    private static final Map<Class<? extends OpenAccountDTO>, IAccountServiceImpl> registry = new HashMap<>();

    // Registers a strategy for a specific DTO class.
    public static void register(Class<? extends OpenAccountDTO> dtoClass, IAccountServiceImpl impl) {
        registry.put(dtoClass, impl);
    }

    // Returns the implementation for the given DTO class.
    public static IAccountServiceImpl create(Class<? extends OpenAccountDTO> dtoClass) {
        IAccountServiceImpl impl = registry.get(dtoClass);
        if (impl == null) {
            throw new IllegalArgumentException("No implementation registered for: " + dtoClass.getName());
        }
        return impl;
    }
}
