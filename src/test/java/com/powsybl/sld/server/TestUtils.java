/**
 * Copyright (c) 2025, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.powsybl.sld.server;

import static io.hypersistence.utils.jdbc.validator.SQLStatementCountValidator.*;

/**
 * @author Charly Boutier <charly.boutier at rte-france.com>
 */
public final class TestUtils {

    private TestUtils() {
        // Utility class
    }

    public static void assertRequestsCount(int select, int insert, int update, int delete) {
        assertSelectCount(select);
        assertInsertCount(insert);
        assertUpdateCount(update);
        assertDeleteCount(delete);
    }
}
