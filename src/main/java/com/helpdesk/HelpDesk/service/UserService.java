package com.helpdesk.HelpDesk.service;

import com.helpdesk.HelpDesk.auth.UserDetailsImpl;
import com.helpdesk.HelpDesk.dto.user.UpdateUserRoleRequest;
import com.helpdesk.HelpDesk.dto.user.UpdateUserStatusRequest;
import com.helpdesk.HelpDesk.dto.user.UserResponse;
import com.helpdesk.HelpDesk.entity.User;
import com.helpdesk.HelpDesk.enums.Roles;
import com.helpdesk.HelpDesk.exception.BusinessRuleViolationException;
import com.helpdesk.HelpDesk.exception.ResourceNotFoundException;
import com.helpdesk.HelpDesk.mapper.UserMapper;
import com.helpdesk.HelpDesk.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@Transactional(readOnly = true)
public class UserService {
    private static final Set<String> SORT_FIELDS = Set.of("id", "email", "fullName", "role", "isEnabled", "createdAt");
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Autowired
    public UserService(
            UserRepository userRepository,
            UserMapper userMapper
    ) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    public UserResponse getUserById(Long id) {
        requireAdmin(false);
        return userMapper.toDTO(findUser(id));
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    public Page<UserResponse> getAllUsers(Pageable pageable) {
        requireAdmin(false);
        Sort sort = pageable.getSort();
        for (Sort.Order order : sort) {
            if (!SORT_FIELDS.contains(order.getProperty())) {
                throw new BusinessRuleViolationException("Unsupported user sort field");
            }
        }
        if (sort.getOrderFor("id") == null) {
            sort = sort.and(Sort.by("id"));
        }
        var page = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        return userRepository.findAll(page).map(userMapper::toDTO);
    }

    @Transactional
    public UserResponse updateUserRole(Long id, UpdateUserRoleRequest request) {
        requireAdmin(true);
        var user = findUser(id);
        if (user.getRole() == Roles.ADMIN) {
            throw new BusinessRuleViolationException("An admin's role cannot be changed");
        }

        user.setRole(request.role());
        var savedUser = userRepository.save(user);
        return userMapper.toDTO(savedUser);
    }

    @Transactional
    public UserResponse updateUserStatus(Long id, UpdateUserStatusRequest request) {
        var actor = requireAdmin(true);
        var user = findUser(id);
        if (user.isEnabled() == request.isEnabled()) {
            return userMapper.toDTO(user);
        }
        if (user.getRole() == Roles.ADMIN && !request.isEnabled()) {
            if (actor.getId().equals(id)) {
                throw new BusinessRuleViolationException("An admin cannot disable their own account");
            }
            if (userRepository.countActiveAdmins(Roles.ADMIN) <= 2) {
                throw new BusinessRuleViolationException("At least two active admins must remain");
            }
        }
        user.setEnabled(request.isEnabled());
        return userMapper.toDTO(userRepository.save(user));
    }

    private User requireAdmin(boolean lockForUpdate) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserDetailsImpl principal)) {
            throw new AuthenticationCredentialsNotFoundException("Authentication required");
        }
        if (principal.getRole() != Roles.ADMIN) {
            throw new AccessDeniedException("Administrator access required");
        }
        if (lockForUpdate) {
            userRepository.lockIdsByRole(Roles.ADMIN);
        }
        var actor = userRepository.findById(principal.getId()).filter(User::isEnabled)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Active account required"));
        if (actor.getRole() != Roles.ADMIN) {
            throw new AccessDeniedException("Administrator access required");
        }
        return actor;
    }
}
