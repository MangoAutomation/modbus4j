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

import com.serotonin.modbus4j.Modbus;
import com.serotonin.modbus4j.ProcessImage;
import com.serotonin.modbus4j.base.ModbusUtils;
import com.serotonin.modbus4j.code.FunctionCode;
import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.serotonin.modbus4j.sero.util.queue.ByteQueue;

/**
 * <p>Write File Record request (function code 0x15 / 21).</p>
 *
 * <p>Encodes one or more sub-requests in a single PDU, each naming a file number, record number
 * and the register data to write there. The single-sub-request constructor covers the common
 * case of writing one record; use the list constructor to write several records across one or
 * more files in a single round trip.</p>
 */
public class WriteFileRecordRequest extends ModbusRequest {
    static final int REFERENCE_TYPE = 6;
    private static final int SUB_REQUEST_HEADER_BYTE_COUNT = 7; // reference type (1) + file number (2) + record number (2) + record length (2)
    private static final int MAX_BYTE_COUNT = 0xFF; // the leading byte-count field is a single unsigned byte

    private List<WriteFileRecordSubRequest> subRequests;

    public WriteFileRecordRequest(int slaveId, int fileNumber, int recordNumber, short[] sdata)
            throws ModbusTransportException {
        super(slaveId);
        this.subRequests = Collections
                .singletonList(new WriteFileRecordSubRequest(fileNumber, recordNumber, convertToBytes(sdata)));
    }

    public WriteFileRecordRequest(int slaveId, List<WriteFileRecordSubRequest> subRequests)
            throws ModbusTransportException {
        super(slaveId);
        this.subRequests = subRequests;
    }

    WriteFileRecordRequest(int slaveId) throws ModbusTransportException {
        super(slaveId);
    }

    /** {@inheritDoc} */
    @Override
    public void validate(Modbus modbus) throws ModbusTransportException {
        if (subRequests == null || subRequests.isEmpty())
            throw new ModbusTransportException("At least one sub-request is required", slaveId);

        int byteCount = 0;
        for (WriteFileRecordSubRequest subRequest : subRequests) {
            validateUnsignedShort(subRequest.getFileNumber(), "file number");
            validateUnsignedShort(subRequest.getRecordNumber(), "record number");

            byte[] data = subRequest.getData();
            if (data.length % 2 != 0)
                throw new ModbusTransportException("Record data must be a whole number of registers, was "
                        + data.length + " byte(s)", slaveId);
            validateUnsignedShort(data.length / 2, "record length");

            byteCount += SUB_REQUEST_HEADER_BYTE_COUNT + data.length;
        }

        if (byteCount > MAX_BYTE_COUNT)
            throw new ModbusTransportException("Sub-requests are too large: " + byteCount
                    + " bytes needed, but the byte count field can only express up to " + MAX_BYTE_COUNT, slaveId);
    }

    private void validateUnsignedShort(int value, String fieldName) throws ModbusTransportException {
        if (value < 0 || value > 0xFFFF)
            throw new ModbusTransportException(fieldName + " must be between 0 and 65535, was " + value, slaveId);
    }

    /** {@inheritDoc} */
    @Override
    protected void writeRequest(ByteQueue queue) {
        int byteCount = 0;
        for (WriteFileRecordSubRequest subRequest : subRequests)
            byteCount += SUB_REQUEST_HEADER_BYTE_COUNT + subRequest.getData().length;
        ModbusUtils.pushByte(queue, byteCount);

        for (WriteFileRecordSubRequest subRequest : subRequests) {
            byte[] data = subRequest.getData();
            ModbusUtils.pushByte(queue, REFERENCE_TYPE);
            ModbusUtils.pushShort(queue, subRequest.getFileNumber());
            ModbusUtils.pushShort(queue, subRequest.getRecordNumber());
            ModbusUtils.pushShort(queue, data.length / 2);
            queue.push(data);
        }
    }

    /** {@inheritDoc} */
    @Override
    protected void readRequest(ByteQueue queue) {
        int byteCount = ModbusUtils.popUnsignedByte(queue);

        List<WriteFileRecordSubRequest> parsed = new ArrayList<>();
        int consumed = 0;
        while (consumed < byteCount) {
            if (queue.size() < SUB_REQUEST_HEADER_BYTE_COUNT)
                throw new IllegalArgumentException(
                        "Truncated Write File Record request: expected a sub-request header but only "
                                + queue.size() + " byte(s) remain");

            int referenceType = ModbusUtils.popUnsignedByte(queue);
            if (referenceType != REFERENCE_TYPE)
                throw new IllegalArgumentException(
                        "Unsupported file record reference type: " + referenceType + ", expected " + REFERENCE_TYPE);
            int fileNumber = ModbusUtils.popUnsignedShort(queue);
            int recordNumber = ModbusUtils.popUnsignedShort(queue);
            int recordLength = ModbusUtils.popUnsignedShort(queue);

            int dataLength = recordLength * 2;
            if (dataLength < 0 || queue.size() < dataLength)
                throw new IllegalArgumentException("Malformed Write File Record sub-request record length: "
                        + recordLength + " (" + dataLength + " bytes), but only " + queue.size()
                        + " byte(s) remain");

            byte[] data = new byte[dataLength];
            queue.pop(data);
            parsed.add(new WriteFileRecordSubRequest(fileNumber, recordNumber, data));

            consumed += SUB_REQUEST_HEADER_BYTE_COUNT + dataLength;
        }
        subRequests = parsed;
    }

    /** {@inheritDoc} */
    @Override
    public byte getFunctionCode() {
        return FunctionCode.WRITE_FILE_RECORD;
    }

    @Override
    ModbusResponse handleImpl(ProcessImage processImage) throws ModbusTransportException {
        throw new ModbusTransportException("Slave-side file record handling is not implemented", slaveId);
    }

    @Override
    ModbusResponse getResponseInstance(int slaveId) throws ModbusTransportException {
        return new WriteFileRecordResponse(slaveId);
    }

    /** Convenience accessor for the common single-sub-request case. */
    public int getFileNumber() {
        return subRequests.get(0).getFileNumber();
    }

    /** Convenience accessor for the common single-sub-request case. */
    public int getRecordNumber() {
        return subRequests.get(0).getRecordNumber();
    }

    /** Convenience accessor for the common single-sub-request case. */
    public byte[] getData() {
        return subRequests.get(0).getData();
    }

    public List<WriteFileRecordSubRequest> getSubRequests() {
        return subRequests;
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "WriteFileRecordRequest [slaveId=" + slaveId + ", subRequests=" + subRequests + "]";
    }
}
