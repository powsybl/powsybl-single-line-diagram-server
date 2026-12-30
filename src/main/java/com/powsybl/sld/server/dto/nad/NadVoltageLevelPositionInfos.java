/**
 * Copyright (c) 2025, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.powsybl.sld.server.dto.nad;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.powsybl.sld.server.entities.nad.NadVoltageLevelConfiguredPositionEntity;
import com.powsybl.sld.server.entities.nad.NadVoltageLevelPositionEntity;
import lombok.*;

/**
 * @author Charly Boutier <charly.boutier at rte-france.com>
 */
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
// JSON names from the fields: from the getter, Jackson would also write "xposition", even with @JsonProperty on the field
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY, getterVisibility = JsonAutoDetect.Visibility.NONE, setterVisibility = JsonAutoDetect.Visibility.NONE)
public class NadVoltageLevelPositionInfos {
    private String voltageLevelId;
    private Double xPosition;
    private Double yPosition;
    private Double xLabelPosition;
    private Double yLabelPosition;

    public NadVoltageLevelPositionEntity toEntity() {
        return NadVoltageLevelPositionEntity.builder()
                .voltageLevelId(voltageLevelId)
                .xPosition(xPosition)
                .yPosition(yPosition)
                .xLabelPosition(xLabelPosition)
                .yLabelPosition(yLabelPosition)
                .build();
    }

    public NadVoltageLevelConfiguredPositionEntity toConfiguredPositionEntity() {
        return NadVoltageLevelConfiguredPositionEntity.builder()
            .voltageLevelId(voltageLevelId)
            .xPosition(xPosition)
            .yPosition(yPosition)
            .xLabelPosition(xLabelPosition)
            .yLabelPosition(yLabelPosition)
            .build();
    }
}
