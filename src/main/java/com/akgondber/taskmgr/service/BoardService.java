package com.akgondber.taskmgr.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.akgondber.taskmgr.dto.BoardRequest;
import com.akgondber.taskmgr.model.AppUser;
import com.akgondber.taskmgr.model.Board;
import com.akgondber.taskmgr.model.Role;
import com.akgondber.taskmgr.model.Workspace;
import com.akgondber.taskmgr.repository.BoardRepository;
import com.akgondber.taskmgr.repository.UserRepository;
import com.akgondber.taskmgr.repository.WorkspaceRepository;

import jakarta.transaction.Transactional;

@Service
public class BoardService {
    private final BoardRepository boardRepository;
    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;

    public BoardService(BoardRepository boardRepository, UserRepository userRepository, WorkspaceRepository workspaceRepository) {
        this.boardRepository = boardRepository;
        this.userRepository = userRepository;
        this.workspaceRepository = workspaceRepository;
    }

    private AppUser getUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    public List<Board> getBoards(Long workspaceId, String username) {
        AppUser user = getUser(username);
        Workspace workspace = workspaceRepository.findByIdAndOrganization(workspaceId, user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found"));
        return boardRepository.findAllByWorkspaceOrderByPositionAscIdAsc(workspace);
    }

    public Board createBoard(BoardRequest request, String username) {
        AppUser user = getUser(username);
        if (user.getRole() == Role.EMPLOYEE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This action is not permitted for the role");
        }
        if (request.workspaceId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Workspace id is required");
        }

        Workspace workspace = workspaceRepository.findByIdAndOrganization(request.workspaceId(), user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found"));

        int nextPosition = boardRepository.findAllByWorkspaceOrderByPositionAscIdAsc(workspace).size();
        Board board = new Board(
            request.name().trim(),
            request.description() != null ? request.description().trim() : null,
            workspace,
            user
        );
        board.setPosition(nextPosition);
        return boardRepository.save(board);
    }

    public Board updateBoard(Long id, BoardRequest request, String username) {
        AppUser user = getUser(username);
        Board board = boardRepository.findByIdAndWorkspace_Organization(id, user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Board not found"));

        if (user.getRole() == Role.EMPLOYEE && !board.getCreator().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot edit this board");
        }

        board.setName(request.name().trim());
        board.setDescription(request.description() != null ? request.description().trim() : null);
        return boardRepository.save(board);
    }

    public void deleteBoard(Long id, String username) {
        AppUser user = getUser(username);
        Board board = boardRepository.findByIdAndWorkspace_Organization(id, user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Board not found"));

        if (user.getRole() != Role.ADMIN && !board.getCreator().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admin or board creator can delete this board");
        }

        boardRepository.delete(board);
    }

    @Transactional
    public List<Board> reorderBoards(Long workspaceId, List<Long> orderedBoardIds, String username) {
        AppUser user = getUser(username);
        Workspace workspace = workspaceRepository.findByIdAndOrganization(workspaceId, user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found"));
        List<Board> orgBoards = boardRepository.findAllByWorkspaceOrderByPositionAscIdAsc(workspace);

        for (int i = 0; i < orderedBoardIds.size(); i++) {
            Long boardId = orderedBoardIds.get(i);
            int pos = i;
            orgBoards.stream()
                    .filter(b -> b.getId().equals(boardId))
                    .findFirst()
                    .ifPresent(b -> b.setPosition(pos));
        }

        return boardRepository.saveAll(orgBoards);
    }
}
