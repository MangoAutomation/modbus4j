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
 * <p>Read File Record request (function code 0x14 / 20).</p>
 *
 * <p>Encodes one or more sub-requests in a single PDU, each naming a file number, record number
 * and record length. The single-sub-request constructor covers the common case of reading one
 * record; use the list constructor to read several records from one or more files in a single
 * round trip.</p>
 */
public class ReadFileRecordRequest extends ModbusRequest {
    static final int REFERENCE_TYPE = 6;
    private static final int SUB_REQUEST_BYTE_COUNT = 7; // reference type (1) + file number (2) + record number (2) + record length (2)
    private static final int MAX_BYTE_COUNT = 0xFF; // the leading byte-count field is a single unsigned byte

    private List<ReadFileRecordSubRequest> subRequests;

    public ReadFileRecordRequest(int slaveId, int fileNumber, int recordNumber, int recordLength)
            throws ModbusTransportException {
        super(slaveId);
        this.subRequests = Collections
                .singletonList(new ReadFileRecordSubRequest(fileNumber, recordNumber, recordLength));
    }

    public ReadFileRecordRequest(int slaveId, List<ReadFileRecordSubRequest> subRequests)
            throws ModbusTransportException {
        super(slaveId);
        this.subRequests = subRequests;
    }

    ReadFileRecordRequest(int slaveId) throws ModbusTransportException {
        super(slaveId);
    }

    /** {@inheritDoc} */
    @Override
    public void validate(Modbus modbus) throws ModbusTransportException {
        if (subRequests == null || subRequests.isEmpty())
            throw new ModbusTransportException("At least one sub-request is required", slaveId);

        for (ReadFileRecordSubRequest subRequest : subRequests) {
            validateUnsignedShort(subRequest.getFileNumber(), "file number");
            validateUnsignedShort(subRequest.getRecordNumber(), "record number");
            validateUnsignedShort(subRequest.getRecordLength(), "record length");
        }

        int byteCount = subRequests.size() * SUB_REQUEST_BYTE_COUNT;
        if (byteCount > MAX_BYTE_COUNT)
            throw new ModbusTransportException(
                    "Too many sub-requests: " + subRequests.size() + " sub-requests would need " + byteCount
                            + " bytes, but the byte count field can only express up to " + MAX_BYTE_COUNT, slaveId);
    }

    private void validateUnsignedShort(int value, String fieldName) throws ModbusTransportException {
        if (value < 0 || value > 0xFFFF)
            throw new ModbusTransportException(fieldName + " must be between 0 and 65535, was " + value, slaveId);
    }

    /** {@inheritDoc} */
    @Override
    protected void writeRequest(ByteQueue queue) {
        ModbusUtils.pushByte(queue, subRequests.size() * SUB_REQUEST_BYTE_COUNT);
        for (ReadFileRecordSubRequest subRequest : subRequests) {
            ModbusUtils.pushByte(queue, REFERENCE_TYPE);
            ModbusUtils.pushShort(queue, subRequest.getFileNumber());
            ModbusUtils.pushShort(queue, subRequest.getRecordNumber());
            ModbusUtils.pushShort(queue, subRequest.getRecordLength());
        }
    }

    /** {@inheritDoc} */
    @Override
    protected void readRequest(ByteQueue queue) {
        int byteCount = ModbusUtils.popUnsignedByte(queue);
        if (byteCount % SUB_REQUEST_BYTE_COUNT != 0)
            throw new IllegalArgumentException(
                    "Read File Record byte count " + byteCount + " is not a multiple of " + SUB_REQUEST_BYTE_COUNT);

        List<ReadFileRecordSubRequest> parsed = new ArrayList<>();
        int consumed = 0;
        while (consumed < byteCount) {
            int referenceType = ModbusUtils.popUnsignedByte(queue);
            if (referenceType != REFERENCE_TYPE)
                throw new IllegalArgumentException(
                        "Unsupported file record reference type: " + referenceType + ", expected " + REFERENCE_TYPE);
            int fileNumber = ModbusUtils.popUnsignedShort(queue);
            int recordNumber = ModbusUtils.popUnsignedShort(queue);
            int recordLength = ModbusUtils.popUnsignedShort(queue);
            parsed.add(new ReadFileRecordSubRequest(fileNumber, recordNumber, recordLength));
            consumed += SUB_REQUEST_BYTE_COUNT;
        }
        subRequests = parsed;
    }

    /** {@inheritDoc} */
    @Override
    public byte getFunctionCode() {
        return FunctionCode.READ_FILE_RECORD;
    }

    @Override
    ModbusResponse handleImpl(ProcessImage processImage) throws ModbusTransportException {
        throw new ModbusTransportException("Slave-side file record handling is not implemented", slaveId);
    }

    @Override
    ModbusResponse getResponseInstance(int slaveId) throws ModbusTransportException {
        return new ReadFileRecordResponse(slaveId);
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
    public int getRecordLength() {
        return subRequests.get(0).getRecordLength();
    }

    public List<ReadFileRecordSubRequest> getSubRequests() {
        return subRequests;
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "ReadFileRecordRequest [slaveId=" + slaveId + ", subRequests=" + subRequests + "]";
    }
}
