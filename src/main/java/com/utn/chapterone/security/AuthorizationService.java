package com.utn.chapterone.security;

import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.repositories.*;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component("authz")
public class AuthorizationService {

    private final UsuarioRepository usuarioRepository;
    private final LecturaRepository lecturaRepository;
    private final ResenaRepository resenaRepository;
    private final ClubRepository clubRepository;
    private final PosteoClubRepository posteoClubRepository;
    private final SolicitudRepository solicitudRepository;
    private final HistorialClubRepository historialClubRepository;

    public AuthorizationService(
            UsuarioRepository usuarioRepository,
            LecturaRepository lecturaRepository,
            ResenaRepository resenaRepository,
            ClubRepository clubRepository,
            PosteoClubRepository posteoClubRepository,
            SolicitudRepository solicitudRepository,
            HistorialClubRepository historialClubRepository
    ) {
        this.usuarioRepository = usuarioRepository;
        this.lecturaRepository = lecturaRepository;
        this.resenaRepository = resenaRepository;
        this.clubRepository = clubRepository;
        this.posteoClubRepository = posteoClubRepository;
        this.solicitudRepository = solicitudRepository;
        this.historialClubRepository = historialClubRepository;
    }

    public Authentication getAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private boolean isAuthenticatedUser(Authentication auth) {
        return auth != null
                && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken);
    }

    public Integer currentUserId() {
        Authentication auth = getAuthentication();
        if (!isAuthenticatedUser(auth)) {
            return null;
        }

        Object principal = auth.getPrincipal();
        if (principal instanceof UserPrincipal up) {
            return up.getId();
        }

        String username = auth.getName();
        if (username != null && !username.isBlank()) {
            return usuarioRepository.findByUsername(username)
                    .map(Usuario::getIdUsuario)
                    .orElse(null);
        }

        return null;
    }

    public String currentUsername() {
        Authentication auth = getAuthentication();
        return isAuthenticatedUser(auth) ? auth.getName() : null;
    }

    public boolean isAdmin() {
        Authentication auth = getAuthentication();
        if (!isAuthenticatedUser(auth)) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> Roles.ROLE_ADMIN.equals(a.getAuthority()));
    }

    public boolean isSelf(Integer usuarioId) {
        if (usuarioId == null) return false;
        if (isAdmin()) return true;
        Integer uid = currentUserId();
        return uid != null && uid.equals(usuarioId);
    }

    public boolean ownsLectura(Integer lecturaId) {
        if (lecturaId == null) return false;
        if (isAdmin()) return true;
        return isLecturaOwner(lecturaId);
    }

    public boolean isLecturaOwner(Integer lecturaId) {
        if (lecturaId == null) return false;
        Integer uid = currentUserId();
        if (uid == null) return false;

        return lecturaRepository.findById(lecturaId)
                .map(l -> l.getUsuario() != null && Objects.equals(l.getUsuario().getIdUsuario(), uid))
                .orElse(false);
    }

    public boolean ownsResena(Integer resenaId) {
        if (resenaId == null) return false;
        if (isAdmin()) return true;
        return isResenaAuthor(resenaId);
    }

    public boolean isResenaAuthor(Integer resenaId) {
        if (resenaId == null) return false;
        Integer uid = currentUserId();
        if (uid == null) return false;

        return resenaRepository.findById(resenaId)
                .map(r -> r.getLectura() != null
                        && r.getLectura().getUsuario() != null
                        && Objects.equals(r.getLectura().getUsuario().getIdUsuario(), uid))
                .orElse(false);
    }

    public boolean isClubAdmin(Integer clubId) {
        if (clubId == null) return false;
        if (isAdmin()) return true;
        return isExactClubAdmin(clubId);
    }

    public boolean isExactClubAdmin(Integer clubId) {
        if (clubId == null) return false;
        Integer uid = currentUserId();
        if (uid == null) return false;

        return clubRepository.findById(clubId)
                .map(c -> c.getAdmin() != null && Objects.equals(c.getAdmin().getIdUsuario(), uid))
                .orElse(false);
    }

    public boolean isClubMember(Integer clubId) {
        if (clubId == null) return false;
        Integer uid = currentUserId();
        if (uid == null) return false;

        return clubRepository.findById(clubId)
                .map(club -> {
                    boolean esAdminClub = club.getAdmin() != null
                            && Objects.equals(club.getAdmin().getIdUsuario(), uid);
                    return esAdminClub || solicitudRepository.esUsuarioMiembroAceptado(clubId, uid);
                })
                .orElse(false);
    }

    public boolean canViewClubContent(Integer clubId) {
        if (clubId == null) return false;
        return clubRepository.findById(clubId)
                .map(club -> !Boolean.TRUE.equals(club.isPrivado())
                        || isAdmin()
                        || isClubMember(clubId))
                .orElse(false);
    }

    public boolean canEditPosteo(Integer posteoId) {
        if (posteoId == null) return false;
        Integer uid = currentUserId();
        if (uid == null) return false;

        return posteoClubRepository.findById(posteoId)
                .map(p -> p.getUsuario() != null && Objects.equals(p.getUsuario().getIdUsuario(), uid))
                .orElse(false);
    }

    public boolean canDeletePosteo(Integer posteoId) {
        if (posteoId == null) return false;
        if (isAdmin()) return true;
        Integer uid = currentUserId();
        if (uid == null) return false;

        return posteoClubRepository.findById(posteoId)
                .map(p -> (p.getUsuario() != null && Objects.equals(p.getUsuario().getIdUsuario(), uid))
                        || esAdminDeClub(p.getClub(), uid))
                .orElse(false);
    }

    public boolean canModeratePosteo(Integer posteoId) {
        if (posteoId == null) return false;
        if (isAdmin()) return true;
        Integer uid = currentUserId();
        if (uid == null) return false;

        return posteoClubRepository.findById(posteoId)
                .map(p -> esAdminDeClub(p.getClub(), uid))
                .orElse(false);
    }

    private boolean esAdminDeClub(Club club, Integer uid) {
        return club != null
                && club.getAdmin() != null
                && Objects.equals(club.getAdmin().getIdUsuario(), uid);
    }

    public boolean canViewSolicitud(Integer solicitudId) {
        if (solicitudId == null) return false;
        if (isAdmin()) return true;
        Integer uid = currentUserId();
        if (uid == null) return false;

        return solicitudRepository.findById(solicitudId)
                .map(s -> (s.getUsuario() != null && Objects.equals(s.getUsuario().getIdUsuario(), uid))
                        || esAdminDeClub(s.getClub(), uid))
                .orElse(false);
    }
    public boolean canManageSolicitud(Integer solicitudId) {
        if (solicitudId == null) return false;
        Integer uid = currentUserId();
        if (uid == null) return false;

        return solicitudRepository.findById(solicitudId)
                .map(s -> s.getClub() != null && s.getClub().getAdmin() != null && Objects.equals(s.getClub().getAdmin().getIdUsuario(), uid))
                .orElse(false);
    }

    public boolean canDeleteSolicitud(Integer solicitudId) {
        if (solicitudId == null) return false;
        if (isAdmin()) return true;
        Integer uid = currentUserId();
        if (uid == null) return false;

        return solicitudRepository.findById(solicitudId)
                .map(s -> (s.getUsuario() != null && Objects.equals(s.getUsuario().getIdUsuario(), uid))
                        || (s.getClub() != null && s.getClub().getAdmin() != null && Objects.equals(s.getClub().getAdmin().getIdUsuario(), uid)))
                .orElse(false);
    }

    public boolean canManageHistorial(Integer historialId) {
        if (historialId == null) return false;
        if (isAdmin()) return true;
        Integer uid = currentUserId();
        if (uid == null) return false;

        return historialClubRepository.findById(historialId)
                .map(h -> h.getClub() != null && h.getClub().getAdmin() != null && Objects.equals(h.getClub().getAdmin().getIdUsuario(), uid))
                .orElse(false);
    }
}
