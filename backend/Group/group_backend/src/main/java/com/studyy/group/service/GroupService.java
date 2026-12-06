package com.studyy.group.service;

import com.studyy.group.dto.GroupDtos.BlockView;
import com.studyy.group.dto.GroupDtos.CreateGroupRequest;
import com.studyy.group.dto.GroupDtos.GroupView;
import com.studyy.group.dto.GroupDtos.MemberView;
import com.studyy.group.dto.GroupDtos.MessageView;
import com.studyy.group.entity.GroupBlock;
import com.studyy.group.entity.GroupMember;
import com.studyy.group.entity.GroupMessage;
import com.studyy.group.entity.GroupMessageFile;
import com.studyy.group.repository.GroupMessageFileRepository;
import com.studyy.group.entity.StudyGroup;
import com.studyy.group.exception.ApiException;
import com.studyy.group.repository.GroupBlockRepository;
import com.studyy.group.repository.GroupMemberRepository;
import com.studyy.group.repository.GroupMessageRepository;
import com.studyy.group.repository.StudyGroupRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class GroupService {

    /** Bo chu de nham (0/O, 1/I) de ma moi doc/go de. */
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 6;
    private static final int MESSAGE_PAGE = 100;
    /** Gioi han file dinh kem cua mot tin nhan. */
    public static final int MAX_FILE_BYTES = 5 * 1024 * 1024;
    /** Chu thich nam trong query nen gioi han ngan de khong vuot gioi han dong yeu cau. */
    public static final int MAX_CAPTION = 300;

    private final StudyGroupRepository groups;
    private final GroupMemberRepository members;
    private final GroupBlockRepository blocks;
    private final GroupMessageRepository messages;
    private final GroupMessageFileRepository files;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();

    public GroupService(
            StudyGroupRepository groups,
            GroupMemberRepository members,
            GroupBlockRepository blocks,
            GroupMessageRepository messages,
            GroupMessageFileRepository files
    ) {
        this.groups = groups;
        this.members = members;
        this.blocks = blocks;
        this.messages = messages;
        this.files = files;
    }

    // ------------------------------------------------------------ nhom

    public GroupView create(long userId, CreateGroupRequest req) {
        String password = blankToNull(req.password());
        StudyGroup group = new StudyGroup(
                newCode(),
                userId,
                req.name().trim(),
                req.description() == null ? "" : req.description().trim(),
                req.maxMembers() == null ? 50 : req.maxMembers(),
                password == null ? null : encoder.encode(password)
        );
        groups.save(group);
        members.save(new GroupMember(group.getId(), userId, nameOf(userId, req.displayName()), GroupMember.OWNER));
        return view(group, userId);
    }

    /** {@code mine=true}: chi nhom da tham gia; nguoc lai: nhom dang mo (moi nhat truoc). */
    @Transactional(readOnly = true)
    public List<GroupView> list(long userId, boolean mine, String query) {
        List<StudyGroup> found;
        if (mine) {
            List<Long> ids = members.findByUserId(userId).stream().map(GroupMember::getGroupId).toList();
            found = ids.isEmpty() ? List.of() : groups.findAllById(ids).stream()
                    .filter(g -> g.getDeletedAt() == null)
                    .toList();
        } else {
            found = groups.findTop200ByDeletedAtIsNullOrderByIdDesc();
        }

        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (!needle.isEmpty()) {
            found = found.stream()
                    .filter(g -> g.getName().toLowerCase(Locale.ROOT).contains(needle))
                    .toList();
        }
        if (found.isEmpty()) {
            return List.of();
        }

        Set<Long> joined = members.findByUserId(userId).stream()
                .map(GroupMember::getGroupId).collect(Collectors.toSet());
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : members.countByGroupIds(found.stream().map(StudyGroup::getId).toList())) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        Map<Long, GroupMember> mine2 = new HashMap<>();
        for (GroupMember m : members.findByUserId(userId)) {
            mine2.put(m.getGroupId(), m);
        }

        List<GroupView> out = new ArrayList<>();
        for (StudyGroup g : found) {
            GroupMember me = mine2.get(g.getId());
            out.add(toView(g, counts.getOrDefault(g.getId(), 0L), joined.contains(g.getId()),
                    me == null ? null : me.getRole()));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public GroupView get(long userId, long groupId) {
        return view(find(groupId), userId);
    }

    @Transactional(readOnly = true)
    public GroupView getByCode(long userId, String code) {
        return view(findByCode(code), userId);
    }

    public void delete(long userId, long groupId) {
        StudyGroup group = find(groupId);
        requireOwner(group, userId);
        purge(group);
    }

    // ------------------------------------------------------ tham gia

    public GroupView join(long userId, long groupId, String password, String displayName) {
        return joinGroup(find(groupId), userId, password, displayName);
    }

    public GroupView joinByCode(long userId, String code, String password, String displayName) {
        return joinGroup(findByCode(code), userId, password, displayName);
    }

    private GroupView joinGroup(StudyGroup group, long userId, String password, String displayName) {
        if (members.existsByGroupIdAndUserId(group.getId(), userId)) {
            return view(group, userId); // da la thanh vien: coi nhu thanh cong
        }
        if (blocks.existsByGroupIdAndUserId(group.getId(), userId)) {
            throw ApiException.forbidden("Bạn đã bị chặn khỏi nhóm này");
        }
        if (group.hasPassword()
                && (password == null || !encoder.matches(password, group.getPasswordHash()))) {
            throw ApiException.forbidden("Mật khẩu nhóm không đúng");
        }
        if (members.countByGroupId(group.getId()) >= group.getMaxMembers()) {
            throw ApiException.conflict("Nhóm đã đầy");
        }
        members.save(new GroupMember(group.getId(), userId, nameOf(userId, displayName), GroupMember.MEMBER));
        return view(group, userId);
    }

    /** Chu nhom roi: nhuong cho nguoi vao som nhat; het nguoi thi xoa nhom. */
    public void leave(long userId, long groupId) {
        StudyGroup group = find(groupId);
        GroupMember me = members.findByGroupIdAndUserId(groupId, userId)
                .orElseThrow(() -> ApiException.notFound("Bạn không ở trong nhóm này"));
        members.delete(me);

        if (!me.isOwner()) {
            return;
        }
        List<GroupMember> rest = members.findByGroupIdOrderByJoinedAtAsc(groupId);
        if (rest.isEmpty()) {
            purge(group);
            return;
        }
        GroupMember next = rest.get(0);
        next.promoteToOwner();
        members.save(next);
        group.changeOwner(next.getUserId());
        groups.save(group);
    }

    // ------------------------------------------------- thanh vien/chan

    @Transactional(readOnly = true)
    public List<MemberView> members(long userId, long groupId) {
        find(groupId);
        requireMember(groupId, userId);
        return members.findByGroupIdOrderByJoinedAtAsc(groupId).stream()
                .map(m -> new MemberView(m.getUserId(), m.getDisplayName(), m.getRole(),
                        m.getJoinedAt(), m.getUserId().equals(userId)))
                .toList();
    }

    /** Chu nhom chan mot nguoi: dua ra khoi nhom va khong cho vao lai. */
    public void block(long userId, long groupId, long targetUserId) {
        StudyGroup group = find(groupId);
        requireOwner(group, userId);
        if (targetUserId == userId) {
            throw ApiException.badRequest("Không thể tự chặn mình");
        }
        if (blocks.existsByGroupIdAndUserId(groupId, targetUserId)) {
            return;
        }
        String name = members.findByGroupIdAndUserId(groupId, targetUserId)
                .map(GroupMember::getDisplayName)
                .orElse("Thành viên " + targetUserId);
        members.findByGroupIdAndUserId(groupId, targetUserId).ifPresent(members::delete);
        blocks.save(new GroupBlock(groupId, targetUserId, name));
    }

    public void unblock(long userId, long groupId, long targetUserId) {
        StudyGroup group = find(groupId);
        requireOwner(group, userId);
        blocks.findByGroupIdAndUserId(groupId, targetUserId).ifPresent(blocks::delete);
    }

    @Transactional(readOnly = true)
    public List<BlockView> blocks(long userId, long groupId) {
        StudyGroup group = find(groupId);
        requireOwner(group, userId);
        return blocks.findByGroupIdOrderByBlockedAtDesc(groupId).stream()
                .map(b -> new BlockView(b.getUserId(), b.getUserName(), b.getBlockedAt()))
                .toList();
    }

    // ----------------------------------------------------- tin nhan

    /**
     * {@code after} = id tin cuoi da co (polling); null = lay {@value #MESSAGE_PAGE}
     * tin moi nhat. Luon tra cu -> moi.
     */
    @Transactional(readOnly = true)
    public List<MessageView> messages(long userId, long groupId, Long after) {
        find(groupId);
        requireMember(groupId, userId);

        List<GroupMessage> found;
        if (after == null) {
            found = new ArrayList<>(messages.findByGroupIdOrderByIdDesc(groupId, PageRequest.of(0, MESSAGE_PAGE)));
            Collections.reverse(found);
        } else {
            found = messages.findByGroupIdAndIdGreaterThanOrderByIdAsc(groupId, after, PageRequest.of(0, MESSAGE_PAGE));
        }
        return found.stream().map(m -> toView(m, userId)).toList();
    }

    public MessageView send(long userId, long groupId, String content) {
        find(groupId);
        GroupMember me = requireMember(groupId, userId);
        String text = content.trim();
        if (text.isEmpty()) {
            throw ApiException.badRequest("Tin nhắn không được để trống");
        }
        GroupMessage saved = messages.save(new GroupMessage(groupId, userId, me.getDisplayName(), text));
        return toView(saved, userId);
    }

    /** Gui file (anh, tai lieu...) vao chat nhom; {@code caption} co the rong. */
    public MessageView sendFile(long userId, long groupId, String fileName, String contentType,
                                String caption, byte[] data) {
        find(groupId);
        GroupMember me = requireMember(groupId, userId);
        if (data.length == 0) {
            throw ApiException.badRequest("Tệp rỗng");
        }
        if (data.length > MAX_FILE_BYTES) {
            throw ApiException.badRequest("Tệp tối đa 5 MB");
        }
        String name = cleanFileName(fileName);
        String type = safeContentType(contentType);
        String text = caption == null ? "" : caption.trim();
        if (text.length() > MAX_CAPTION) {
            throw ApiException.badRequest("Chú thích tối đa " + MAX_CAPTION + " ký tự");
        }
        GroupMessage msg = new GroupMessage(groupId, userId, me.getDisplayName(), text);
        msg.attach(name, type, data.length);
        GroupMessage saved = messages.save(msg);
        files.save(new GroupMessageFile(saved.getId(), data));
        return toView(saved, userId);
    }

    /** Thu hoi tin cua chinh minh: xoa noi dung + file, cac may khac thay "da thu hoi". */
    public MessageView recall(long userId, long groupId, long messageId) {
        find(groupId);
        requireMember(groupId, userId);
        GroupMessage m = messages.findById(messageId)
                .filter(x -> x.getGroupId().equals(groupId))
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy tin nhắn"));
        if (!m.getSenderUserId().equals(userId)) {
            throw ApiException.forbidden("Bạn chỉ thu hồi được tin của mình");
        }
        if (!m.isDeleted()) {
            m.recall();
            messages.save(m);
            files.deleteByMessageId(messageId);
        }
        return toView(m, userId);
    }

    /** Noi dung file cua mot tin; chi thanh vien nhom, va khong con sau khi thu hoi. */
    @Transactional(readOnly = true)
    public StoredFile file(long userId, long groupId, long messageId) {
        find(groupId);
        requireMember(groupId, userId);
        GroupMessage m = messages.findById(messageId)
                .filter(x -> x.getGroupId().equals(groupId) && !x.isDeleted()
                        && x.getAttachmentName() != null)
                .orElseThrow(() -> ApiException.notFound("Không có tệp đính kèm"));
        GroupMessageFile f = files.findById(messageId)
                .orElseThrow(() -> ApiException.notFound("Không có tệp đính kèm"));
        return new StoredFile(m.getAttachmentName(), m.getAttachmentType(), f.getData());
    }

    public record StoredFile(String name, String contentType, byte[] data) {
    }

    /** Anh duoc hien truc tiep trong chat; moi kieu khac chi duoc tai ve (octet-stream). */
    private static final Set<String> INLINE_TYPES =
            Set.of("image/jpeg", "image/png", "image/gif", "image/webp");

    /**
     * Chi tin kieu anh an toan; HTML, SVG, kieu co ky tu dai dien (image/*) hay ma thieu deu
     * thanh octet-stream de khong bi trinh duyet / client dien giai thanh noi dung chay duoc.
     */
    static String safeContentType(String raw) {
        if (raw == null) {
            return "application/octet-stream";
        }
        int semi = raw.indexOf(';');
        String base = (semi >= 0 ? raw.substring(0, semi) : raw).trim().toLowerCase(Locale.ROOT);
        return INLINE_TYPES.contains(base) ? base : "application/octet-stream";
    }

    /** Bo duong dan, ky tu dieu khien (ke ca bidi U+202E) va ky tu cam; giu ten ngan. */
    static String cleanFileName(String raw) {
        String n = raw == null ? "" : raw.trim();
        int slash = Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\'));
        if (slash >= 0) {
            n = n.substring(slash + 1);
        }
        n = n.replaceAll("[\\p{Cntrl}\\p{Cf}\"<>:*?|]", "_").trim();
        if (n.isEmpty() || n.equals(".") || n.equals("..")) {
            n = "tep";
        }
        return n.length() > 200 ? n.substring(n.length() - 200) : n;
    }

    /**
     * Kiem tra quyen truoc khi doc body tep (tranh doc 5 MB cho nguoi khong co quyen).
     * Controller goi ham nay truoc {@code readNBytes}.
     */
    @Transactional(readOnly = true)
    public void requireCanSend(long userId, long groupId) {
        find(groupId);
        requireMember(groupId, userId);
    }

    // ------------------------------------------------------ noi bo

    /** Dung cho service khac (vd Meeting) kiem tra quyen vao phong cua nhom. */
    @Transactional(readOnly = true)
    public boolean isMember(long userId, long groupId) {
        return groups.findByIdAndDeletedAtIsNull(groupId).isPresent()
                && members.existsByGroupIdAndUserId(groupId, userId);
    }

    private StudyGroup find(long groupId) {
        return groups.findByIdAndDeletedAtIsNull(groupId)
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy nhóm"));
    }

    private StudyGroup findByCode(String code) {
        return groups.findByCodeAndDeletedAtIsNull(code.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> ApiException.notFound("Mã nhóm không đúng"));
    }

    private GroupMember requireMember(long groupId, long userId) {
        return members.findByGroupIdAndUserId(groupId, userId)
                .orElseThrow(() -> ApiException.forbidden("Bạn chưa tham gia nhóm này"));
    }

    private void requireOwner(StudyGroup group, long userId) {
        if (!group.getOwnerUserId().equals(userId)) {
            throw ApiException.forbidden("Chỉ chủ nhóm mới có quyền này");
        }
    }

    private void purge(StudyGroup group) {
        // Tep dinh kem xoa truoc tin nhan bang mot cau lenh, khong nap noi dung vao bo nho
        // va khong phu thuoc vao ON DELETE CASCADE (H2 cua test khong co khoa ngoai).
        files.deleteByGroupId(group.getId());
        messages.deleteByGroupId(group.getId());
        blocks.deleteByGroupId(group.getId());
        members.deleteByGroupId(group.getId());
        group.markDeleted();
        groups.save(group);
    }

    private GroupView view(StudyGroup group, long userId) {
        GroupMember me = members.findByGroupIdAndUserId(group.getId(), userId).orElse(null);
        return toView(group, members.countByGroupId(group.getId()), me != null,
                me == null ? null : me.getRole());
    }

    private static GroupView toView(StudyGroup g, long memberCount, boolean joined, String role) {
        return new GroupView(
                g.getId(),
                joined ? g.getCode() : null,
                g.getName(),
                g.getDescription(),
                g.getMaxMembers(),
                memberCount,
                g.hasPassword(),
                joined,
                role,
                g.getCreatedAt());
    }

    private static MessageView toView(GroupMessage m, long userId) {
        return new MessageView(m.getId(), m.getSenderUserId(), m.getSenderName(),
                m.getContent(), m.getCreatedAt(), m.getSenderUserId().equals(userId),
                m.isDeleted(), m.getAttachmentName(), m.getAttachmentType(),
                m.getAttachmentSize());
    }

    private String newCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
            }
            String code = sb.toString();
            if (!groups.existsByCode(code)) {
                return code;
            }
        }
        throw ApiException.conflict("Không tạo được mã nhóm, vui lòng thử lại");
    }

    private static String nameOf(long userId, String displayName) {
        String name = blankToNull(displayName);
        return name == null ? "Thành viên " + userId : name;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
