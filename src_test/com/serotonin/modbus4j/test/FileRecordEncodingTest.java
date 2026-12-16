package com.serotonin.modbus4j.test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.serotonin.modbus4j.msg.ModbusRequest;
import com.serotonin.modbus4j.msg.ModbusResponse;
import com.serotonin.modbus4j.msg.ReadFileRecordRequest;
import com.serotonin.modbus4j.msg.ReadFileRecordResponse;
import com.serotonin.modbus4j.msg.ReadFileRecordSubRequest;
import com.serotonin.modbus4j.msg.WriteFileRecordRequest;
import com.serotonin.modbus4j.msg.WriteFileRecordResponse;
import com.serotonin.modbus4j.msg.WriteFileRecordSubRequest;
import com.serotonin.modbus4j.sero.util.queue.ByteQueue;

/**
 * Wire-layout and round-trip tests for Read/Write File Record (function codes 0x14/0x15). All
 * data values here are arbitrary placeholders chosen only to exercise the encoding; they carry no
 * real-world meaning.
 */
public class FileRecordEncodingTest {

    // ---- Read File Record request ----

    @Test
    public void readRequestSingle_encodesExpectedBytes() throws Exception {
        ReadFileRecordRequest request = new ReadFileRecordRequest(1, 5, 12, 2);
        byte[] actual = encode(request);
        assertArrayEquals(toBytes(1, 0x14, 7, 6, 0, 5, 0, 12, 0, 2), actual);
    }

    @Test
    public void readRequestSingle_roundTrips() throws Exception {
        ReadFileRecordRequest original = new ReadFileRecordRequest(1, 5, 12, 2);
        ReadFileRecordRequest parsed = (ReadFileRecordRequest) ModbusRequest
                .createModbusRequest(new ByteQueue(encode(original)));

        assertEquals(5, parsed.getFileNumber());
        assertEquals(12, parsed.getRecordNumber());
        assertEquals(2, parsed.getRecordLength());
    }

    @Test
    public void readRequestMulti_encodesExpectedBytes() throws Exception {
        List<ReadFileRecordSubRequest> subRequests = Arrays.asList(new ReadFileRecordSubRequest(5, 12, 2),
                new ReadFileRecordSubRequest(9, 3, 1));
        ReadFileRecordRequest request = new ReadFileRecordRequest(1, subRequests);

        byte[] actual = encode(request);
        assertArrayEquals(toBytes(1, 0x14, 14, 6, 0, 5, 0, 12, 0, 2, 6, 0, 9, 0, 3, 0, 1), actual);
    }

    @Test
    public void readRequestMulti_roundTrips() throws Exception {
        List<ReadFileRecordSubRequest> subRequests = Arrays.asList(new ReadFileRecordSubRequest(5, 12, 2),
                new ReadFileRecordSubRequest(9, 3, 1));
        ReadFileRecordRequest original = new ReadFileRecordRequest(1, subRequests);

        ReadFileRecordRequest parsed = (ReadFileRecordRequest) ModbusRequest
                .createModbusRequest(new ByteQueue(encode(original)));

        assertEquals(2, parsed.getSubRequests().size());
        assertEquals(5, parsed.getSubRequests().get(0).getFileNumber());
        assertEquals(12, parsed.getSubRequests().get(0).getRecordNumber());
        assertEquals(2, parsed.getSubRequests().get(0).getRecordLength());
        assertEquals(9, parsed.getSubRequests().get(1).getFileNumber());
        assertEquals(3, parsed.getSubRequests().get(1).getRecordNumber());
        assertEquals(1, parsed.getSubRequests().get(1).getRecordLength());
    }

    @Test
    public void readRequest_rejectsEmptySubRequestList() throws Exception {
        ReadFileRecordRequest request = new ReadFileRecordRequest(1, Collections.<ReadFileRecordSubRequest>emptyList());
        assertThrows(ModbusTransportException.class, () -> request.validate(null));
    }

    @Test
    public void readRequest_rejectsOutOfRangeFileNumber() throws Exception {
        ReadFileRecordRequest request = new ReadFileRecordRequest(1, 70000, 12, 2);
        assertThrows(ModbusTransportException.class, () -> request.validate(null));
    }

    @Test
    public void readRequest_rejectsMalformedByteCount() {
        // byte count of 8 is not a multiple of the 7-byte sub-request size
        byte[] malformed = toBytes(1, 0x14, 8, 6, 0, 5, 0, 12, 0, 2);
        assertThrows(IllegalArgumentException.class,
                () -> ModbusRequest.createModbusRequest(new ByteQueue(malformed)));
    }

    // ---- Read File Record response ----

    @Test
    public void readResponseSingle_decodes() throws Exception {
        byte[] data = toBytes(0x11, 0x22, 0x33, 0x44);
        byte[] wire = toBytes(1, 0x14, 6, 5, 6, 0x11, 0x22, 0x33, 0x44);

        ReadFileRecordResponse response = (ReadFileRecordResponse) ModbusResponse
                .createModbusResponse(new ByteQueue(wire));

        assertArrayEquals(data, response.getData());
    }

    @Test
    public void readResponseMulti_decodesDifferentLengthSubResponses() throws Exception {
        // first sub-response: 1 register (2 bytes); second: 2 registers (4 bytes)
        byte[] wire = toBytes(1, 0x14, 4 + 6, 3, 6, 0xAA, 0xBB, 5, 6, 0x01, 0x02, 0x03, 0x04);

        ReadFileRecordResponse response = (ReadFileRecordResponse) ModbusResponse
                .createModbusResponse(new ByteQueue(wire));

        assertEquals(2, response.getSubResponseData().size());
        assertArrayEquals(toBytes(0xAA, 0xBB), response.getSubResponseData().get(0));
        assertArrayEquals(toBytes(0x01, 0x02, 0x03, 0x04), response.getSubResponseData().get(1));
    }

    @Test
    public void readResponse_rejectsMalformedSubResponseLength() {
        // sub-response length of 0 is invalid: it must be at least 1 (the reference type byte)
        byte[] malformed = toBytes(1, 0x14, 2, 0, 6);
        assertThrows(IllegalArgumentException.class,
                () -> ModbusResponse.createModbusResponse(new ByteQueue(malformed)));
    }

    // ---- Write File Record request ----

    @Test
    public void writeRequestSingle_encodesExpectedBytes() throws Exception {
        WriteFileRecordRequest request = new WriteFileRecordRequest(1, 5, 12,
                new short[] { (short) 0x1122, (short) 0x3344 });

        byte[] actual = encode(request);
        assertArrayEquals(toBytes(1, 0x15, 11, 6, 0, 5, 0, 12, 0, 2, 0x11, 0x22, 0x33, 0x44), actual);
    }

    @Test
    public void writeRequestSingle_roundTrips() throws Exception {
        WriteFileRecordRequest original = new WriteFileRecordRequest(1, 5, 12,
                new short[] { (short) 0x1122, (short) 0x3344 });

        WriteFileRecordRequest parsed = (WriteFileRecordRequest) ModbusRequest
                .createModbusRequest(new ByteQueue(encode(original)));

        assertEquals(5, parsed.getFileNumber());
        assertEquals(12, parsed.getRecordNumber());
        assertArrayEquals(toBytes(0x11, 0x22, 0x33, 0x44), parsed.getData());
    }

    @Test
    public void writeRequestMulti_roundTrips() throws Exception {
        List<WriteFileRecordSubRequest> subRequests = Arrays.asList(
                new WriteFileRecordSubRequest(5, 12, toBytes(0x11, 0x22)),
                new WriteFileRecordSubRequest(9, 3, toBytes(0x01, 0x02, 0x03, 0x04)));
        WriteFileRecordRequest original = new WriteFileRecordRequest(1, subRequests);

        WriteFileRecordRequest parsed = (WriteFileRecordRequest) ModbusRequest
                .createModbusRequest(new ByteQueue(encode(original)));

        assertEquals(2, parsed.getSubRequests().size());
        assertEquals(5, parsed.getSubRequests().get(0).getFileNumber());
        assertArrayEquals(toBytes(0x11, 0x22), parsed.getSubRequests().get(0).getData());
        assertEquals(9, parsed.getSubRequests().get(1).getFileNumber());
        assertArrayEquals(toBytes(0x01, 0x02, 0x03, 0x04), parsed.getSubRequests().get(1).getData());
    }

    @Test
    public void writeRequest_rejectsOutOfRangeRecordNumber() throws Exception {
        WriteFileRecordRequest request = new WriteFileRecordRequest(1, 5, -1, new short[] { 0 });
        assertThrows(ModbusTransportException.class, () -> request.validate(null));
    }

    // ---- Write File Record response (echoes the request shape) ----

    @Test
    public void writeResponseSingle_decodes() throws Exception {
        byte[] wire = toBytes(1, 0x15, 11, 6, 0, 5, 0, 12, 0, 2, 0x11, 0x22, 0x33, 0x44);

        WriteFileRecordResponse response = (WriteFileRecordResponse) ModbusResponse
                .createModbusResponse(new ByteQueue(wire));

        assertEquals(5, response.getFileNumber());
        assertEquals(12, response.getRecordNumber());
        assertArrayEquals(toBytes(0x11, 0x22, 0x33, 0x44), response.getData());
    }

    @Test
    public void writeResponseMulti_decodes() throws Exception {
        byte[] wire = toBytes(1, 0x15,
                7 + 2 + 7 + 4, // byte count
                6, 0, 5, 0, 12, 0, 1, 0x11, 0x22, //
                6, 0, 9, 0, 3, 0, 2, 0x01, 0x02, 0x03, 0x04);

        WriteFileRecordResponse response = (WriteFileRecordResponse) ModbusResponse
                .createModbusResponse(new ByteQueue(wire));

        assertEquals(2, response.getSubResponses().size());
        assertEquals(5, response.getSubResponses().get(0).getFileNumber());
        assertArrayEquals(toBytes(0x11, 0x22), response.getSubResponses().get(0).getData());
        assertEquals(9, response.getSubResponses().get(1).getFileNumber());
        assertArrayEquals(toBytes(0x01, 0x02, 0x03, 0x04), response.getSubResponses().get(1).getData());
    }

    // ---- helpers ----

    private static byte[] encode(ModbusRequest request) {
        ByteQueue queue = new ByteQueue();
        request.write(queue);
        byte[] bytes = new byte[queue.size()];
        queue.peek(bytes, 0, bytes.length);
        return bytes;
    }

    private static byte[] toBytes(int... values) {
        byte[] bytes = new byte[values.length];
        for (int i = 0; i < values.length; i++)
            bytes[i] = (byte) values[i];
        return bytes;
    }
}
