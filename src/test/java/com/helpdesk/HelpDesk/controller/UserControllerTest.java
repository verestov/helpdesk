package com.helpdesk.HelpDesk.controller;

import com.helpdesk.HelpDesk.auth.JwtCore;
import com.helpdesk.HelpDesk.auth.UserDetailsImpl;
import com.helpdesk.HelpDesk.entity.User;
import com.helpdesk.HelpDesk.enums.Roles;
import com.helpdesk.HelpDesk.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class UserControllerTest {
    private static final String URL = "/api/v1/users";
    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy security;
    @Autowired UserRepository users;
    @Autowired JwtCore jwt;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    private User account(Roles role) {
        var user = new User();
        user.setEmail(UUID.randomUUID() + "@example.test");
        user.setFullName("Test user");
        user.setRole(role);
        user.setPassword("unused");
        user.setCreatedAt(LocalDateTime.now());
        return users.save(user);
    }

    private String bearer(User user) {
        var principal = UserDetailsImpl.build(user);
        return "Bearer " + jwt.generateToken(UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities()));
    }

    @Test
    void adminCanPageUsersAndManageNonAdminAccounts() throws Exception {
        var admin = account(Roles.ADMIN);
        var customer = account(Roles.CUSTOMER);
        var token = bearer(admin);
        mvc.perform(get(URL).header("Authorization", token).param("size", "1").param("sort", "id,desc"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(customer.getId()))
                .andExpect(jsonPath("$.content[0].password").doesNotExist())
                .andExpect(jsonPath("$.page.size").value(1));
        mvc.perform(get(URL).header("Authorization", token).param("page", "1")
                        .param("size", "1").param("sort", "id,desc"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(admin.getId()));
        mvc.perform(get(URL).header("Authorization", token).param("sort", "password"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch(URL + "/{id}/role", customer.getId()).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"SUPPORT\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("SUPPORT"));
        mvc.perform(patch(URL + "/{id}/status", customer.getId()).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"isEnabled\":false}"))
                .andExpect(status().isOk());
        mvc.perform(get(URL + "/{id}", customer.getId()).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(customer.getId()));
        assertFalse(users.findById(customer.getId()).orElseThrow().isEnabled());
    }

    @Test
    void userManagementRequiresAdmin() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        for (Roles role : new Roles[]{Roles.SUPPORT, Roles.CUSTOMER}) {
            var user = account(role);
            String token = bearer(user);
            mvc.perform(get(URL).header("Authorization", token)).andExpect(status().isForbidden());
            mvc.perform(get(URL + "/{id}", user.getId()).header("Authorization", token)).andExpect(status().isForbidden());
            mvc.perform(patch(URL + "/{id}/role", user.getId()).header("Authorization", token)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ADMIN\"}"))
                    .andExpect(status().isForbidden());
            mvc.perform(patch(URL + "/{id}/status", user.getId()).header("Authorization", token)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"isEnabled\":false}"))
                    .andExpect(status().isForbidden());
        }
    }
}
