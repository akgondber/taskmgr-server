package com.akgondber.taskmgr.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.akgondber.taskmgr.dto.BoardRequest;
import com.akgondber.taskmgr.model.Board;
import com.akgondber.taskmgr.service.BoardService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/boards")
public class BoardController {
    private final BoardService boardService;

    public BoardController(BoardService boardService) {
        this.boardService = boardService;
    }

    @GetMapping 
    public List<Board> getBoards(@RequestParam Long workspaceId, Authentication authentication) {
        return boardService.getBoards(workspaceId, authentication.getName());
    }

    @PostMapping
    public ResponseEntity<Board> createBoard(@Valid @RequestBody BoardRequest request, Authentication authentication) {
        Board created = boardService.createBoard(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{id}")
    public Board updateBoard(@PathVariable Long id, @Valid @RequestBody BoardRequest request, Authentication authentication) {
        return boardService.updateBoard(id, request, authentication.getName());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBoard(@PathVariable Long id, Authentication authentication) {
        boardService.deleteBoard(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/reorder")
    public List<Board> reorderBoards(@RequestParam Long workspaceId, @RequestBody List<Long> orderedBoardIds, Authentication authentication) {
        return boardService.reorderBoards(workspaceId, orderedBoardIds, authentication.getName());
    }
}
