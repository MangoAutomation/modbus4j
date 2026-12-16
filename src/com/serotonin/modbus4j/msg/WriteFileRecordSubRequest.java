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
 * <p>One sub-request of a {@link WriteFileRecordRequest}: which file, which record, and the
 * register data to write there. A single PDU may carry several of these. {@link
 * WriteFileRecordResponse} reuses this same type, since a successful write response echoes the
 * request's sub-requests verbatim.</p>
 */
public class WriteFileRecordSubRequest {
    private final int fileNumber;
    private final int recordNumber;
    private final byte[] data;

    public WriteFileRecordSubRequest(int fileNumber, int recordNumber, byte[] data) {
        this.fileNumber = fileNumber;
        this.recordNumber = recordNumber;
        this.data = data;
    }

    public int getFileNumber() {
        return fileNumber;
    }

    public int getRecordNumber() {
        return recordNumber;
    }

    public byte[] getData() {
        return data;
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "WriteFileRecordSubRequest [fileNumber=" + fileNumber + ", recordNumber=" + recordNumber + ", data="
                + java.util.Arrays.toString(data) + "]";
    }
}
