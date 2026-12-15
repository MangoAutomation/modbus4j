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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.serotonin.modbus4j.base.ModbusUtils;
import com.serotonin.modbus4j.code.FunctionCode;
import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.serotonin.modbus4j.sero.util.queue.ByteQueue;

/**
 * <p>Write File Record response (function code 0x15 / 21).</p>
 *
 * <p>Per the vendor spec, a successful response echoes the write request verbatim (reference
 * type, file number, record number, record length and the data written), so this class mirrors
 * {@link WriteFileRecordRequest}'s wire layout exactly, including support for several
 * sub-responses per PDU.</p>
 */
public class WriteFileRecordResponse extends ModbusResponse {
    private static final int SUB_RESPONSE_HEADER_BYTE_COUNT = 7;

    private List<WriteFileRecordSubRequest> subResponses = Collections.emptyList();

    WriteFileRecordResponse(int slaveId) throws ModbusTransportException {
        super(slaveId);
    }

    WriteFileRecordResponse(int slaveId, List<WriteFileRecordSubRequest> subResponses)
            throws ModbusTransportException {
        super(slaveId);
        this.subResponses = subResponses;
    }

    /** {@inheritDoc} */
    @Override
    public byte getFunctionCode() {
        return FunctionCode.WRITE_FILE_RECORD;
    }

    /** {@inheritDoc} */
    @Override
    protected void writeResponse(ByteQueue queue) {
        int byteCount = 0;
        for (WriteFileRecordSubRequest subResponse : subResponses)
            byteCount += SUB_RESPONSE_HEADER_BYTE_COUNT + subResponse.getData().length;
        ModbusUtils.pushByte(queue, byteCount);

        for (WriteFileRecordSubRequest subResponse : subResponses) {
            byte[] data = subResponse.getData();
            ModbusUtils.pushByte(queue, WriteFileRecordRequest.REFERENCE_TYPE);
            ModbusUtils.pushShort(queue, subResponse.getFileNumber());
            ModbusUtils.pushShort(queue, subResponse.getRecordNumber());
            ModbusUtils.pushShort(queue, data.length / 2);
            queue.push(data);
        }
    }

    /** {@inheritDoc} */
    @Override
    protected void readResponse(ByteQueue queue) {
        int byteCount = ModbusUtils.popUnsignedByte(queue);

        List<WriteFileRecordSubRequest> parsed = new ArrayList<>();
        int consumed = 0;
        while (consumed < byteCount) {
            if (queue.size() < SUB_RESPONSE_HEADER_BYTE_COUNT)
                throw new IllegalArgumentException(
                        "Truncated Write File Record response: expected a sub-response header but only "
                                + queue.size() + " byte(s) remain");

            int referenceType = ModbusUtils.popUnsignedByte(queue);
            if (referenceType != WriteFileRecordRequest.REFERENCE_TYPE)
                throw new IllegalArgumentException("Unsupported file record reference type: " + referenceType
                        + ", expected " + WriteFileRecordRequest.REFERENCE_TYPE);
            int fileNumber = ModbusUtils.popUnsignedShort(queue);
            int recordNumber = ModbusUtils.popUnsignedShort(queue);
            int recordLength = ModbusUtils.popUnsignedShort(queue);

            int dataLength = recordLength * 2;
            if (dataLength < 0 || queue.size() < dataLength)
                throw new IllegalArgumentException("Malformed Write File Record sub-response record length: "
                        + recordLength + " (" + dataLength + " bytes), but only " + queue.size()
                        + " byte(s) remain");

            byte[] data = new byte[dataLength];
            queue.pop(data);
            parsed.add(new WriteFileRecordSubRequest(fileNumber, recordNumber, data));

            consumed += SUB_RESPONSE_HEADER_BYTE_COUNT + dataLength;
        }
        subResponses = parsed;
    }

    /** Convenience accessor for the common single-sub-request case. */
    public int getFileNumber() {
        return subResponses.get(0).getFileNumber();
    }

    /** Convenience accessor for the common single-sub-request case. */
    public int getRecordNumber() {
        return subResponses.get(0).getRecordNumber();
    }

    /** Convenience accessor for the common single-sub-request case. */
    public byte[] getData() {
        return subResponses.get(0).getData();
    }

    public List<WriteFileRecordSubRequest> getSubResponses() {
        return subResponses;
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "WriteFileRecordResponse [slaveId=" + slaveId + ", exceptionCode=" + exceptionCode
                + ", isException()=" + isException() + ", subResponses=" + subResponses + "]";
    }
}
