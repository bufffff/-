package com.learning.service;

import com.learning.entity.Chapter;
import com.learning.entity.Note;
import com.learning.repository.ChapterRepository;
import com.learning.repository.CourseRepository;
import com.learning.repository.NoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NoteService {

    private final NoteRepository noteRepository;
    private final ChapterRepository chapterRepository;
    private final CourseRepository courseRepository;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getNotesByUser(Long userId, Long courseId, Long chapterId) {
        List<Note> notes = chapterId != null
            ? noteRepository.findByUserIdAndChapterIdOrderByPositionAsc(userId, chapterId)
            : noteRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return notes.stream().map(this::toNoteMap).collect(Collectors.toList());
    }

    @Transactional
    public Map<String, Object> createNote(Long userId, String content, Long chapterId, Integer position) {
        Note n = new Note();
        n.setUserId(userId);
        n.setChapterId(chapterId);
        n.setContent(content != null ? content : "");
        n.setPosition(position != null ? position : 0);
        Note saved = noteRepository.save(n);
        return toNoteMap(saved);
    }

    @Transactional
    public Map<String, Object> updateNote(Long noteId, Long userId, String content, Integer position) {
        Note n = noteRepository.findById(noteId)
            .orElseThrow(() -> new RuntimeException("笔记不存在"));
        if (!n.getUserId().equals(userId)) {
            throw new RuntimeException("无权编辑");
        }
        if (content != null) {
            n.setContent(content);
        }
        if (position != null) {
            n.setPosition(position);
        }
        Note saved = noteRepository.save(n);
        return toNoteMap(saved);
    }

    @Transactional
    public void deleteNote(Long noteId, Long userId) {
        Note n = noteRepository.findById(noteId).orElseThrow(() -> new RuntimeException("笔记不存在"));
        if (!n.getUserId().equals(userId)) throw new RuntimeException("无权删除");
        noteRepository.delete(n);
    }

    private Map<String, Object> toNoteMap(Note n) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", n.getId());
        m.put("userId", n.getUserId());
        m.put("chapterId", n.getChapterId());
        m.put("content", n.getContent());
        m.put("position", n.getPosition());
        m.put("timePoint", n.getPosition());
        m.put("time", n.getCreatedAt() != null ? n.getCreatedAt().format(FMT) : "");
        Chapter ch = chapterRepository.findById(n.getChapterId()).orElse(null);
        m.put("chapterTitle", ch != null ? ch.getTitle() : "");
        m.put("courseId", ch != null ? ch.getCourseId() : null);
        if (ch != null) {
            courseRepository.findById(ch.getCourseId()).ifPresent(c -> m.put("courseName", c.getTitle()));
        }
        return m;
    }
}

