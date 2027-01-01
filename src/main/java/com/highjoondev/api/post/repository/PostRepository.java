package com.highjoondev.api.post.repository;

import com.highjoondev.api.post.dto.PostMenuRow;
import com.highjoondev.api.post.entity.Post;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, UUID> {
    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, UUID id);

    /** 수정, 삭제도 쓰는 조회라 숨김 여부로 거르지 않음 */
    @EntityGraph(attributePaths = {"category", "category.parent", "postTags", "postTags.tag"})
    Optional<Post> findBySlug(String slug);

    /** 조회수 증가 시 유효한 게시물 판정 및 ID 확보 용도 */
    Optional<Post> findBySlugAndIsHiddenFalse(String slug);

    /** 추천 자리가 찼는지 검사용. 숨긴 글도 포함해서 조회 */
    Optional<Post> findFirstByIsFeaturedTrue();

    /**
     * 추천 글 1건
     * - 만약 추천 글이 2건 이상이면, 가장 최근에 발행된 글 반환
     */
    @EntityGraph(attributePaths = {"category", "category.parent"})
    Optional<Post> findFirstByIsFeaturedTrueAndIsHiddenFalseOrderByPublishedAtDescIdDesc();

    /**
     * 목록
     * - 발행일, id 순으로 정렬
     */
    @EntityGraph(attributePaths = {"category", "category.parent"})
    Page<Post> findByIsHiddenFalseOrderByPublishedAtDescIdDesc(Pageable pageable);

    /**
     * 이전 글
     * - 현재 글보다 먼저 발행된 것 중에서 가장 최근 글
     */
    @Query("""
        SELECT p FROM Post p
        WHERE p.isHidden = false
          AND (p.publishedAt < :publishedAt
               OR (p.publishedAt = :publishedAt AND p.id < :id))
        ORDER BY p.publishedAt DESC, p.id DESC
        LIMIT 1
        """)
    Optional<Post> findPreviousPost(@Param("publishedAt") Instant publishedAt, @Param("id") UUID id);

    /**
     * 다음 글
     * - 현재 글보다 나중에 발행된 것 중에서 가장 빠른 글
     */
    @Query("""
        SELECT p FROM Post p
        WHERE p.isHidden = false
          AND (p.publishedAt > :publishedAt
               OR (p.publishedAt = :publishedAt AND p.id > :id))
        ORDER BY p.publishedAt ASC, p.id ASC
        LIMIT 1
        """)
    Optional<Post> findNextPost(@Param("publishedAt") Instant publishedAt, @Param("id") UUID id);

    /**
     * 카테고리 별 목록
     * @param categoryIds 카테고리 ID 목록
     * @param pageable 페이지네이션
     */
    @EntityGraph(attributePaths = {"category", "category.parent"})
    Page<Post> findByIsHiddenFalseAndCategoryIdInOrderByPublishedAtDescIdDesc(
            Collection<UUID> categoryIds, Pageable pageable);

    /**
     * 특정 게시물을 제외하고 또 다른 추천 게시물이 있는지 확인
     * @param id 검사에서 제외할 게시물 ID
     */
    Optional<Post> findFirstByIsFeaturedTrueAndIdNot(UUID id);

    /**
     * 태그별 목록
     * - 발행일, id 순으로 정렬
     * @param tagName 태그 이름
     * @param pageable 페이지네이션
     */
    @EntityGraph(attributePaths = {"category", "category.parent"})
    Page<Post> findByIsHiddenFalseAndPostTags_Tag_NameOrderByPublishedAtDescIdDesc(String tagName, Pageable pageable);

    /**
     * 카테고리와 태그로 거른 목록
     * - 두 조건을 모두 만족하는 글만
     * - 발행일, id 순으로 정렬
     * @param categoryIds 카테고리 ID 목록
     * @param tagName 태그 이름
     * @param pageable 페이지네이션
     */
    @EntityGraph(attributePaths = {"category", "category.parent"})
    Page<Post> findByIsHiddenFalseAndCategoryIdInAndPostTags_Tag_NameOrderByPublishedAtDescIdDesc(
            Collection<UUID> categoryIds, String tagName, Pageable pageable);

    /** 조회수 1 증가 */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Post p SET p.viewCount = p.viewCount + 1 WHERE p.id = :id")
    void increaseViewCount(@Param("id") UUID id);

    /** 게시물의 조회수 조회 */
    @Query("SELECT p.viewCount FROM Post p WHERE p.id = :id")
    int findViewCountById(@Param("id") UUID id);

    /**
     * 사이드바 메뉴용 게시물 행 목록
     * - 제목과 slug 만 조회
     * - 숨김 글과 미분류 글 제외
     */
    @Query("""
        SELECT p.category.id AS categoryId, p.title AS title, p.slug AS slug
        FROM Post p
        WHERE p.isHidden = false AND p.category IS NOT NULL
        ORDER BY p.publishedAt DESC, p.id DESC
        """)
    List<PostMenuRow> findMenuRows();

    @EntityGraph(attributePaths = "category")
    @Query("""
        SELECT p FROM Post p
        WHERE p.isHidden = false
          AND (locate(lower(:query), lower(p.title)) > 0
               OR locate(lower(:query), lower(p.description)) > 0
               OR EXISTS (SELECT 1 FROM PostTag pt
                          WHERE pt.post = p
                            AND locate(lower(:query), lower(pt.tag.name)) > 0))
        ORDER BY p.publishedAt DESC, p.id DESC
        LIMIT 30
        """)
    List<Post> search(@Param("query") String query);
}
