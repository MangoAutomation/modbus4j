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
 * <p>Read File Record response (function code 0x14 / 20).</p>
 *
 * <p>Decodes one or more sub-responses per PDU, matching {@link ReadFileRecordRequest}. Each
 * sub-response is positionally matched to the sub-request that produced it (the wire format
 * carries no file/record identifiers in the response, only data), and self-describes its own
 * length, so this does not need to know the original sub-request count to decode correctly.</p>
 */
public class ReadFileRecordResponse extends ModbusResponse {
    private List<byte[]> subResponseData = Collections.emptyList();

    ReadFileRecordResponse(int slaveId) throws ModbusTransportException {
        super(slaveId);
    }

    ReadFileRecordResponse(int slaveId, List<byte[]> subResponseData) throws ModbusTransportException {
        super(slaveId);
        this.subResponseData = subResponseData;
    }

    /** {@inheritDoc} */
    @Override
    public byte getFunctionCode() {
        return FunctionCode.READ_FILE_RECORD;
    }

    /** {@inheritDoc} */
    @Override
    protected void writeResponse(ByteQueue queue) {
        int totalLength = 0;
        for (byte[] data : subResponseData)
            totalLength += 2 + data.length; // sub-response length byte + reference type + data
        ModbusUtils.pushByte(queue, totalLength);

        for (byte[] data : subResponseData) {
            ModbusUtils.pushByte(queue, 1 + data.length); // reference type + data
            ModbusUtils.pushByte(queue, ReadFileRecordRequest.REFERENCE_TYPE);
            queue.push(data);
        }
    }

    /** {@inheritDoc} */
    @Override
    protected void readResponse(ByteQueue queue) {
        int totalLength = ModbusUtils.popUnsignedByte(queue);

        List<byte[]> parsed = new ArrayList<>();
        int consumed = 0;
        while (consumed < totalLength) {
            if (queue.size() < 2)
                throw new IllegalArgumentException(
                        "Truncated Read File Record response: expected a sub-response header but only "
                                + queue.size() + " byte(s) remain");

            int subResponseLength = ModbusUtils.popUnsignedByte(queue);
            int referenceType = ModbusUtils.popUnsignedByte(queue);
            if (referenceType != ReadFileRecordRequest.REFERENCE_TYPE)
                throw new IllegalArgumentException("Unsupported file record reference type: " + referenceType
                        + ", expected " + ReadFileRecordRequest.REFERENCE_TYPE);

            int dataLength = subResponseLength - 1;
            if (dataLength < 0 || queue.size() < dataLength)
                throw new IllegalArgumentException(
                        "Malformed Read File Record sub-response length: " + subResponseLength);

            byte[] data = new byte[dataLength];
            queue.pop(data);
            parsed.add(data);

            consumed += 2 + dataLength;
        }
        subResponseData = parsed;
    }

    /** Convenience accessor for the common single-sub-request case. */
    public byte[] getData() {
        return subResponseData.isEmpty() ? new byte[0] : subResponseData.get(0);
    }

    /** Convenience accessor for the common single-sub-request case. */
    public short[] getShortData() {
        return convertToShorts(getData());
    }

    public List<byte[]> getSubResponseData() {
        return subResponseData;
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "ReadFileRecordResponse [slaveId=" + slaveId + ", exceptionCode=" + exceptionCode
                + ", isException()=" + isException() + ", subResponseData=" + subResponseData + "]";
    }
}
