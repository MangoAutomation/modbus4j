/*
 * ============================================================================
 * GNU General Public License
 * ============================================================================
 *
 * Copyright (C) 2006-2011 Serotonin Software Technologies Inc. http://serotoninsoftware.com
 * @author Matthew Lohbihler
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.serotonin.modbus4j.msg;

/**
 * <p>One sub-request of a {@link ReadFileRecordRequest}: which file, which record, and how many
 * registers to read from it. A single PDU may carry several of these.</p>
 */
public class ReadFileRecordSubRequest {
    private final int fileNumber;
    private final int recordNumber;
    private final int recordLength;

    public ReadFileRecordSubRequest(int fileNumber, int recordNumber, int recordLength) {
        this.fileNumber = fileNumber;
        this.recordNumber = recordNumber;
        this.recordLength = recordLength;
    }

    public int getFileNumber() {
        return fileNumber;
    }

    public int getRecordNumber() {
        return recordNumber;
    }

    public int getRecordLength() {
        return recordLength;
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "ReadFileRecordSubRequest [fileNumber=" + fileNumber + ", recordNumber=" + recordNumber
                + ", recordLength=" + recordLength + "]";
    }
}
