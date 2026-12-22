/**
 * Copyright (c) 2025, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.powsybl.sld.server;

import com.powsybl.sld.server.dto.nad.NadConfigInfos;
import com.powsybl.sld.server.dto.nad.NadVoltageLevelPositionInfos;
import com.powsybl.sld.server.entities.nad.NadConfigEntity;
import com.powsybl.sld.server.repository.NadConfigRepository;
import com.vladmihalcea.sql.SQLStatementCountValidator;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import java.util.*;
import static com.powsybl.sld.server.TestUtils.assertRequestsCount;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

/**
 * @author Charly Boutier <charly.boutier at rte-france.com>
 */
@SpringBootTest
@Tag("IntegrationTest")
class NetworkAreaDiagramServiceTest {

    private static final UUID NONEXISTANT_UUID = UUID.fromString("00000000-0000-0000-0000-000000000000");
    private static final UUID FILTER_UUID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    private NadConfigRepository nadConfigRepository;

    @Autowired
    private NetworkAreaDiagramService networkAreaDiagramService;

    @BeforeEach
    void setUp() {
        nadConfigRepository.deleteAll();
    }

    NadConfigInfos createNadConfigDto() {

        NadVoltageLevelPositionInfos vlPositionInfos1 = NadVoltageLevelPositionInfos.builder()
                .voltageLevelId("VL1")
                .xPosition(1.0)
                .yPosition(1.1)
                .xLabelPosition(1.2)
                .yLabelPosition(1.3)
                .build();

        NadVoltageLevelPositionInfos vlPositionInfos2 = NadVoltageLevelPositionInfos.builder()
                .voltageLevelId("VL2")
                .xPosition(2.0)
                .yPosition(2.1)
                .xLabelPosition(2.2)
                .yLabelPosition(2.3)
                .build();

        ArrayList<NadVoltageLevelPositionInfos> positions = new ArrayList<>();
        positions.add(vlPositionInfos1);
        positions.add(vlPositionInfos2);

        return NadConfigInfos.builder()
                .voltageLevelIds(Set.of("VL1"))
                .scalingFactor(300000)
                .positions(positions)
                .filterUuid(FILTER_UUID)
                .filterName("filter")
                .voltageLevelToOmitIds(Set.of("VL3"))
                .build();
    }

    @Test
    void testReadNadConfigNotFound() {
        assertThrows(RuntimeException.class, () -> networkAreaDiagramService.getNetworkAreaDiagramConfig(NONEXISTANT_UUID), HttpStatus.NOT_FOUND.toString());
    }

    @Test
    void testCreateAndReadNadConfig() {
        UUID nadConfigId = networkAreaDiagramService.createNetworkAreaDiagramConfig(createNadConfigDto());

        NadConfigInfos nadConfigDto = networkAreaDiagramService.getNetworkAreaDiagramConfig(nadConfigId);

        assertEquals(1, nadConfigDto.getVoltageLevelIds().size());
        assertEquals(2, nadConfigDto.getPositions().size());
        assertEquals(FILTER_UUID, nadConfigDto.getFilterUuid());
        assertEquals("filter", nadConfigDto.getFilterName());
        assertEquals(Set.of("VL3"), nadConfigDto.getVoltageLevelToOmitIds());

        // Check position
        Optional<NadVoltageLevelPositionInfos> vl1Position = nadConfigDto.getPositions().stream()
                .filter(pos -> "VL1".equals(pos.getVoltageLevelId()))
                .findFirst();
        assertTrue(vl1Position.isPresent());
        assertEquals(1.0, vl1Position.get().getXPosition(), 0.001);
        assertEquals(1.1, vl1Position.get().getYPosition(), 0.001);
        assertEquals(1.2, vl1Position.get().getXLabelPosition(), 0.001);
        assertEquals(1.3, vl1Position.get().getYLabelPosition(), 0.001);
    }

    @Test
    void testUpdateNadConfigNotFound() {
        NadConfigInfos configInfos = new NadConfigInfos();
        assertThrows(RuntimeException.class, () -> networkAreaDiagramService.updateNetworkAreaDiagramConfig(NONEXISTANT_UUID, configInfos), HttpStatus.NOT_FOUND.toString());
    }

    @Test
    void testDuplicateNadConfig() {
        UUID originNadConfigId = networkAreaDiagramService.createNetworkAreaDiagramConfig(createNadConfigDto());
        UUID duplicateNadConfigId = networkAreaDiagramService.duplicateNetworkAreaDiagramConfig(originNadConfigId);

        NadConfigInfos originNadConfigInfos = networkAreaDiagramService.getNetworkAreaDiagramConfig(originNadConfigId);
        NadConfigInfos duplicateNadConfigInfos = networkAreaDiagramService.getNetworkAreaDiagramConfig(duplicateNadConfigId);

        // A new id, everything else is the same
        assertNotEquals(originNadConfigInfos.getId(), duplicateNadConfigInfos.getId());
        assertThat(duplicateNadConfigInfos).usingRecursiveComparison().ignoringFields("id").isEqualTo(originNadConfigInfos);
    }

    @Test
    void testDuplicateNadConfigNotFound() {
        assertThrows(RuntimeException.class, () -> networkAreaDiagramService.duplicateNetworkAreaDiagramConfig(UUID.randomUUID()), HttpStatus.NOT_FOUND.toString());
        assertEquals(0, nadConfigRepository.count());
    }

    @Test
    void testUpdateNadConfig() {
        UUID nadConfigId = networkAreaDiagramService.createNetworkAreaDiagramConfig(createNadConfigDto());

        // Everything is replaced, the position of VL2 included
        NadConfigInfos otherNadConfig = NadConfigInfos.builder()
                .voltageLevelIds(Set.of("VL2", "VL4"))
                .voltageLevelToOmitIds(Set.of("VL5"))
                .scalingFactor(600000)
                .positions(List.of(
                        NadVoltageLevelPositionInfos.builder().voltageLevelId("VL2").xPosition(65.0).yPosition(2.1).build(),
                        NadVoltageLevelPositionInfos.builder().voltageLevelId("VL4").xPosition(4.0).yPosition(4.1).build()))
                .filterUuid(UUID.randomUUID())
                .filterName("other filter")
                .build();
        networkAreaDiagramService.updateNetworkAreaDiagramConfig(nadConfigId, otherNadConfig);
        assertThat(networkAreaDiagramService.getNetworkAreaDiagramConfig(nadConfigId))
                .usingRecursiveComparison().ignoringFields("id").ignoringCollectionOrder().isEqualTo(otherNadConfig);

        networkAreaDiagramService.updateNetworkAreaDiagramConfig(nadConfigId, new NadConfigInfos());
        assertThat(networkAreaDiagramService.getNetworkAreaDiagramConfig(nadConfigId))
                .usingRecursiveComparison().ignoringFields("id").isEqualTo(new NadConfigInfos());
    }

    @Test
    void testUpdateNadConfigOnlyWritesWhatChanged() {
        UUID nadConfigId = networkAreaDiagramService.createNetworkAreaDiagramConfig(createNadConfigDto());

        // VL4 is added and VL2 moved, nothing else changes
        NadConfigInfos nadConfigUpdate = createNadConfigDto();
        nadConfigUpdate.setVoltageLevelIds(Set.of("VL1", "VL4"));
        nadConfigUpdate.getPositions().getLast().setXPosition(65.0);
        SQLStatementCountValidator.reset();
        networkAreaDiagramService.updateNetworkAreaDiagramConfig(nadConfigId, nadConfigUpdate);

        // The config and its lists are read, then VL4 is inserted and the position of VL2 updated
        assertRequestsCount(3, 1, 1, 0);
        assertThat(networkAreaDiagramService.getNetworkAreaDiagramConfig(nadConfigId))
                .usingRecursiveComparison().ignoringFields("id").ignoringCollectionOrder().isEqualTo(nadConfigUpdate);
    }

    @Test
    void testUpdateNadConfigVoltageLevelIdsUniqueness() {
        UUID nadConfigId = networkAreaDiagramService.createNetworkAreaDiagramConfig(createNadConfigDto());

        NadConfigInfos nadConfigUpdate = new NadConfigInfos();

        // Test that we do not add new positions if multiple instances of the same voltage level ID are sent
        NadVoltageLevelPositionInfos newPositionA = new NadVoltageLevelPositionInfos();
        newPositionA.setVoltageLevelId("VL1");
        newPositionA.setXPosition(0.1111);

        NadVoltageLevelPositionInfos newPositionB = new NadVoltageLevelPositionInfos();
        newPositionB.setVoltageLevelId("VL1");
        newPositionB.setXPosition(0.2222);

        NadVoltageLevelPositionInfos newPositionC = new NadVoltageLevelPositionInfos();
        newPositionC.setVoltageLevelId("VL1");
        newPositionC.setXPosition(0.3333);

        nadConfigUpdate.setPositions(List.of(newPositionA, newPositionB, newPositionC));

        networkAreaDiagramService.updateNetworkAreaDiagramConfig(nadConfigId, nadConfigUpdate);

        // Test after update
        NadConfigInfos nadConfigDtoPostUpdate = networkAreaDiagramService.getNetworkAreaDiagramConfig(nadConfigId);
        assertEquals(1, nadConfigDtoPostUpdate.getPositions().size());
        Optional<NadVoltageLevelPositionInfos> vl1PositionPostUpdate = nadConfigDtoPostUpdate.getPositions().stream()
                .filter(pos -> "VL1".equals(pos.getVoltageLevelId()))
                .findFirst();
        assertTrue(vl1PositionPostUpdate.isPresent());

        assertEquals(0.3333, vl1PositionPostUpdate.get().getXPosition(), 0.001); // Should have been updated with the last instance of the new positions
    }

    @Test
    void testDeleteNadConfig() {
        UUID nadConfigId = networkAreaDiagramService.createNetworkAreaDiagramConfig(createNadConfigDto());
        networkAreaDiagramService.getNetworkAreaDiagramConfig(nadConfigId);
        networkAreaDiagramService.deleteNetworkAreaDiagramConfig(nadConfigId);

        assertThrows(RuntimeException.class, () -> networkAreaDiagramService.getNetworkAreaDiagramConfig(nadConfigId), HttpStatus.NOT_FOUND.toString());
    }

    @Test
    @Transactional
    void testCreateMultipleNetworkAreaDiagramConfigs() {
        // Create multiple configs
        NadConfigInfos config1 = createNadConfigDto();

        NadConfigInfos config2 = createNadConfigDto();
        config2.setVoltageLevelIds(Set.of("VL2", "VL3"));

        NadConfigInfos config3 = createNadConfigDto();
        config3.setVoltageLevelIds(Set.of("VL4"));

        List<NadConfigInfos> configs = List.of(config1, config2, config3);

        // Verify repository is empty before creation
        assertEquals(0, nadConfigRepository.count());

        // Create multiple configs
        networkAreaDiagramService.createNetworkAreaDiagramConfigs(configs);

        // Verify all configs were created
        assertEquals(3, nadConfigRepository.count());

        // Verify each config was saved correctly
        List<NadConfigInfos> savedConfigs = nadConfigRepository.findAll().stream()
            .map(NadConfigEntity::toDto)
            .toList();

        assertEquals(3, savedConfigs.size());

        // Check that the configs have different IDs (UUIDs were generated or preserved)
        Set<UUID> configIds = savedConfigs.stream()
            .map(NadConfigInfos::getId)
            .collect(java.util.stream.Collectors.toSet());
        assertEquals(3, configIds.size()); // All IDs should be unique
    }

    @Test
    void testCreateMultipleNetworkAreaDiagramConfigsWithProvidedUUIDs() {
        // Test that provided UUIDs are preserved
        UUID predefinedId1 = UUID.randomUUID();
        UUID predefinedId2 = UUID.randomUUID();

        NadConfigInfos config1 = createNadConfigDto();
        config1.setId(predefinedId1);

        NadConfigInfos config2 = createNadConfigDto();
        config2.setId(predefinedId2);

        List<NadConfigInfos> configs = List.of(config1, config2);

        networkAreaDiagramService.createNetworkAreaDiagramConfigs(configs);

        // Verify configs were saved with the provided UUIDs
        NadConfigInfos savedConfig1 = networkAreaDiagramService.getNetworkAreaDiagramConfig(predefinedId1);
        NadConfigInfos savedConfig2 = networkAreaDiagramService.getNetworkAreaDiagramConfig(predefinedId2);

        assertEquals(predefinedId1, savedConfig1.getId());
        assertEquals(predefinedId2, savedConfig2.getId());
    }

    @Test
    void testDeleteMultipleNetworkAreaDiagramConfigs() {
        // Create multiple configs first
        UUID config1Id = networkAreaDiagramService.createNetworkAreaDiagramConfig(createNadConfigDto());
        UUID config2Id = networkAreaDiagramService.createNetworkAreaDiagramConfig(createNadConfigDto());
        UUID config3Id = networkAreaDiagramService.createNetworkAreaDiagramConfig(createNadConfigDto());

        // Verify all configs exist
        assertEquals(3, nadConfigRepository.count());
        assertDoesNotThrow(() -> networkAreaDiagramService.getNetworkAreaDiagramConfig(config1Id));
        assertDoesNotThrow(() -> networkAreaDiagramService.getNetworkAreaDiagramConfig(config2Id));
        assertDoesNotThrow(() -> networkAreaDiagramService.getNetworkAreaDiagramConfig(config3Id));

        // Delete multiple configs
        List<UUID> configsToDelete = List.of(config1Id, config3Id);
        networkAreaDiagramService.deleteNetworkAreaDiagramConfigs(configsToDelete);

        // Verify only config2 remains
        assertEquals(1, nadConfigRepository.count());
        assertThrows(RuntimeException.class, () -> networkAreaDiagramService.getNetworkAreaDiagramConfig(config1Id));
        assertDoesNotThrow(() -> networkAreaDiagramService.getNetworkAreaDiagramConfig(config2Id));
        assertThrows(RuntimeException.class, () -> networkAreaDiagramService.getNetworkAreaDiagramConfig(config3Id));
    }

    @Test
    void testDeleteMultipleNetworkAreaDiagramConfigsEmptyList() {
        // Create some configs first
        networkAreaDiagramService.createNetworkAreaDiagramConfig(createNadConfigDto());
        networkAreaDiagramService.createNetworkAreaDiagramConfig(createNadConfigDto());

        assertEquals(2, nadConfigRepository.count());

        // Delete with empty list should not affect anything
        networkAreaDiagramService.deleteNetworkAreaDiagramConfigs(List.of());

        // Verify no configs were deleted
        assertEquals(2, nadConfigRepository.count());
    }

    @Test
    void testDeleteMultipleNetworkAreaDiagramConfigsNonExistentIds() {
        // Create one config
        UUID existingConfigId = networkAreaDiagramService.createNetworkAreaDiagramConfig(createNadConfigDto());
        assertEquals(1, nadConfigRepository.count());

        // Try to delete a mix of existing and non-existing IDs
        UUID nonExistentId1 = UUID.randomUUID();
        UUID nonExistentId2 = UUID.randomUUID();

        List<UUID> configsToDelete = List.of(existingConfigId, nonExistentId1, nonExistentId2);

        // This should not throw an exception and should delete the existing config
        assertDoesNotThrow(() -> networkAreaDiagramService.deleteNetworkAreaDiagramConfigs(configsToDelete));

        // Verify the existing config was deleted
        assertEquals(0, nadConfigRepository.count());
        assertThrows(RuntimeException.class, () -> networkAreaDiagramService.getNetworkAreaDiagramConfig(existingConfigId));
    }
}
