package com.example.demo.controller;

import com.example.demo.domain.StudyRoom;
import com.example.demo.domain.StudyRoomMember;
import com.example.demo.repository.StudyRoomMemberRepository;
import com.example.demo.repository.StudyRoomRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/rooms")
public class StudyRoomController {

    private final StudyRoomRepository roomRepository;
    private final StudyRoomMemberRepository memberRepository;

    public StudyRoomController(StudyRoomRepository roomRepository,
                               StudyRoomMemberRepository memberRepository) {
        this.roomRepository = roomRepository;
        this.memberRepository = memberRepository;
    }

    // ✅ 방 생성 요청 DTO
    public static record RoomCreateReq(String name, String description, String host) {}

    // ✅ 방 참여 / 나가기 요청 DTO
    public static record JoinReq(String username) {}

    // 🟢 방 만들기 : POST /rooms
    @PostMapping
    public StudyRoom createRoom(@RequestBody RoomCreateReq req) {
        StudyRoom room = new StudyRoom();
        room.setName(req.name());
        room.setDescription(req.description());
        room.setHost(req.host()); // 방장 아이디
        return roomRepository.save(room);
    }

    // 🔵 방 목록 보기 : GET /rooms
    @GetMapping
    public List<StudyRoom> listRooms() {
        return roomRepository.findAll();
    }

    // 🔵 방 하나 상세 : GET /rooms/{id}
    @GetMapping("/{id}")
    public StudyRoom getRoom(@PathVariable Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("room not found: " + id));
    }

    // 🟡 방 참여하기 : POST /rooms/{id}/join
    @PostMapping("/{id}/join")
    public String joinRoom(@PathVariable Long id,
                           @RequestBody JoinReq req) {

        StudyRoom room = roomRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("room not found: " + id));

        // ⚠️ 여기서부터는 전부 메모리에서 필터링 → 안전함

        // 이미 참여한 사람인지 체크 (중복 참여 방지)
        boolean alreadyJoined = memberRepository.findAll().stream()
                .anyMatch(m ->
                        m.getRoom().getId().equals(id) &&
                        m.getUsername().equals(req.username())
                );

        if (alreadyJoined) {
            return "이미 이 방에 참여한 사용자입니다.";
        }

        StudyRoomMember member = new StudyRoomMember();
        member.setRoom(room);
        member.setUsername(req.username());

        memberRepository.save(member);

        return "참여 완료";
    }

    // 🔵 방 참여 인원 목록 보기 : GET /rooms/{id}/members
    @GetMapping("/{id}/members")
    public List<StudyRoomMember> listMembers(@PathVariable Long id) {
        return memberRepository.findAll().stream()
                .filter(m -> m.getRoom().getId().equals(id))
                .toList();
    }

    // 🔴 방 나가기 : DELETE /rooms/{id}/leave?username=아이디
    @DeleteMapping("/{id}/leave")
    public String leaveRoom(@PathVariable Long id,
                            @RequestParam String username) {

        // 방 존재 확인
        roomRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("room not found: " + id));

        // 이 방에 참여 중인 멤버 목록 필터링
        List<StudyRoomMember> targetMembers = memberRepository.findAll().stream()
                .filter(m ->
                        m.getRoom().getId().equals(id) &&
                        m.getUsername().equals(username)
                )
                .toList();

        if (targetMembers.isEmpty()) {
            return "해당 방에 참여 중이 아닙니다.";
        }

        memberRepository.deleteAll(targetMembers);

        return "방 나가기 완료";
    }

    // 🔴 방 삭제하기 : DELETE /rooms/{id}?host=방장아이디
    @DeleteMapping("/{id}")
    public String deleteRoom(@PathVariable Long id,
                             @RequestParam String host) {

        StudyRoom room = roomRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("room not found: " + id));

        // 방장 검증
        if (!room.getHost().equals(host)) {
            throw new RuntimeException("방장만 방을 삭제할 수 있습니다.");
        }


        // 이 방 멤버 전부 삭제
        List<StudyRoomMember> members = memberRepository.findAll().stream()
                .filter(m -> m.getRoom().getId().equals(id))
                .toList();

        memberRepository.deleteAll(members);

        // 방 삭제
        roomRepository.delete(room);

        return "방 삭제 완료";
    }
}
