/*
 *
 *  Licensed to the Apache Software Foundation (ASF) under one or more
 *  contributor license agreements.  See the NOTICE file distributed with
 *  this work for additional information regarding copyright ownership.
 *  The ASF licenses this file to You under the Apache License, Version 2.0
 *  (the "License"); you may not use this file except in compliance with
 *  the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 */

package org.dinky.service.impl;

import org.dinky.context.TenantContextHolder;
import org.dinky.data.constant.BaseConstant;
import org.dinky.data.exception.BusException;
import org.dinky.data.model.SysToken;
import org.dinky.data.model.rbac.UserRole;
import org.dinky.data.model.rbac.UserTenant;
import org.dinky.mapper.TokenMapper;
import org.dinky.mybatis.service.impl.SuperServiceImpl;
import org.dinky.service.TokenService;
import org.dinky.service.UserRoleService;
import org.dinky.service.UserTenantService;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cn.dev33.satoken.stp.StpUtil;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TokenServiceImpl extends SuperServiceImpl<TokenMapper, SysToken> implements TokenService {

    private final UserRoleService userRoleService;
    private final UserTenantService userTenantService;

    /**
     * remove token by id
     *
     * @param tokenId token id
     * @return delete result code
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeTokenById(Integer tokenId) {
        SysToken sysToken = getById(tokenId);
        if (sysToken == null) {
            return false;
        }
        assertCanManage(sysToken);
        String tokenValue = sysToken.getTokenValue();
        boolean removed = removeById(tokenId);
        if (removed && tokenValue != null && !tokenValue.isEmpty()) {
            // Clear only this token's login state; leave other sessions for the same user intact.
            StpUtil.logoutByTokenValue(tokenValue);
        }
        return removed;
    }

    /**
     * add or update token
     *
     * @param token token
     * @return add or update code
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveOrUpdateSysToken(SysToken token) {
        normalizeAndValidate(token);
        return this.saveOrUpdate(token);
    }

    /**
     * Restrict token ownership fields to the caller's authorized scope.
     */
    public void normalizeAndValidate(SysToken token) {
        if (token == null) {
            throw new BusException("token is required");
        }
        int loginId = StpUtil.getLoginIdAsInt();
        Integer currentTenantId = (Integer) TenantContextHolder.get();
        boolean superAdmin = loginId == BaseConstant.ADMIN_ID;

        if (token.getId() != null) {
            SysToken existing = getById(token.getId());
            if (existing == null) {
                throw new BusException("token does not exist");
            }
            assertCanManage(existing);
            if (!superAdmin) {
                // Non-admin callers cannot reassign ownership on update.
                token.setUserId(existing.getUserId());
                token.setTenantId(existing.getTenantId());
            }
        }

        if (!superAdmin) {
            token.setUserId(loginId);
            if (currentTenantId != null) {
                token.setTenantId(currentTenantId);
            }
        }

        if (token.getUserId() == null) {
            throw new BusException("token userId is required");
        }
        if (token.getTenantId() == null) {
            throw new BusException("token tenantId is required");
        }

        if (!superAdmin) {
            if (!Objects.equals(token.getUserId(), loginId)) {
                throw new BusException("cannot create or update token for another user");
            }
            if (currentTenantId != null && !Objects.equals(token.getTenantId(), currentTenantId)) {
                throw new BusException("cannot create or update token for another tenant");
            }
            assertUserBelongsToTenant(token.getUserId(), token.getTenantId());
            if (token.getRoleId() != null) {
                assertUserHasRole(token.getUserId(), token.getRoleId());
            }
        } else {
            assertUserBelongsToTenant(token.getUserId(), token.getTenantId());
            if (token.getRoleId() != null) {
                assertUserHasRole(token.getUserId(), token.getRoleId());
            }
        }
    }

    private void assertCanManage(SysToken existing) {
        int loginId = StpUtil.getLoginIdAsInt();
        if (loginId == BaseConstant.ADMIN_ID) {
            return;
        }
        Integer currentTenantId = (Integer) TenantContextHolder.get();
        if (!Objects.equals(existing.getUserId(), loginId)) {
            throw new BusException("cannot manage token owned by another user");
        }
        if (currentTenantId != null && !Objects.equals(existing.getTenantId(), currentTenantId)) {
            throw new BusException("cannot manage token owned by another tenant");
        }
    }

    private void assertUserBelongsToTenant(Integer userId, Integer tenantId) {
        List<UserTenant> userTenants = userTenantService.getUserTenantByUserId(userId);
        boolean matched = userTenants.stream().anyMatch(ut -> Objects.equals(ut.getTenantId(), tenantId));
        if (!matched) {
            throw new BusException("user does not belong to the selected tenant");
        }
    }

    private void assertUserHasRole(Integer userId, Integer roleId) {
        List<UserRole> userRoles = userRoleService.getUserRoleByUserId(userId);
        boolean matched = userRoles.stream().anyMatch(ur -> Objects.equals(ur.getRoleId(), roleId));
        if (!matched) {
            throw new BusException("user does not have the selected role");
        }
    }
}
