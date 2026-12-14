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

package org.dinky.data.dto;

import org.dinky.data.enums.UserType;
import org.dinky.data.model.rbac.User;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Fields accepted when importing users from LDAP. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "LdapImportUserDTO", description = "LDAP import user fields")
public class LdapImportUserDTO {

    @ApiModelProperty(value = "Username", required = true, dataType = "String")
    private String username;

    @ApiModelProperty(value = "Nickname", dataType = "String")
    private String nickname;

    public User toUser() {
        User user = new User();
        user.setUsername(username);
        user.setNickname(nickname);
        user.setUserType(UserType.LDAP.getCode());
        user.setEnabled(true);
        user.setIsDelete(false);
        user.setSuperAdminFlag(false);
        return user;
    }
}
