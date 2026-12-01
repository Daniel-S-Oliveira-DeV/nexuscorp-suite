package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.config.AppProperties;
import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class StorageService {

    private final Path uploadRoot;
    private final Path floorplanRoot;

    public StorageService(AppProperties properties) {
        this.uploadRoot = Paths.get(properties.getStorage().getUploadDir()).toAbsolutePath().normalize();
        this.floorplanRoot = Paths.get(properties.getStorage().getFloorplanDir()).toAbsolutePath().normalize();
        criarDiretorio(this.uploadRoot);
        criarDiretorio(this.floorplanRoot);
    }

    public String salvarAnexoChamado(Long chamadoId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("EMPTY_FILE", "O arquivo enviado está vazio.");
        }
        String extensao = extrairExtensao(file.getOriginalFilename());
        String nomeSeguro = "chamado_" + chamadoId + "_" + UUID.randomUUID() + extensao;
        return gravarArquivo(uploadRoot, nomeSeguro, file);
    }

    public String salvarImagemPlanta(Long plantaId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("EMPTY_FILE", "A imagem da planta está vazia.");
        }
        String extensao = extrairExtensao(file.getOriginalFilename());
        String nomeSeguro = "planta_" + plantaId + "_" + UUID.randomUUID() + extensao;
        return gravarArquivo(floorplanRoot, nomeSeguro, file);
    }

    public Resource carregarAnexo(String caminhoRelativo) {
        return carregarArquivo(uploadRoot, caminhoRelativo);
    }

    public Resource carregarPlanta(String caminhoRelativo) {
        return carregarArquivo(floorplanRoot, caminhoRelativo);
    }

    private String gravarArquivo(Path raiz, String nomeArquivo, MultipartFile file) {
        try {
            Path destino = raiz.resolve(nomeArquivo).normalize();
            if (!destino.startsWith(raiz)) {
                throw new BusinessException("INVALID_PATH", "Caminho de arquivo inválido.");
            }
            Files.copy(file.getInputStream(), destino, StandardCopyOption.REPLACE_EXISTING);
            return nomeArquivo;
        } catch (IOException ex) {
            throw new BusinessException("STORAGE_WRITE_ERROR", "Falha ao salvar arquivo no servidor: " + ex.getMessage());
        }
    }

    private Resource carregarArquivo(Path raiz, String nomeArquivo) {
        try {
            Path alvo = raiz.resolve(nomeArquivo).normalize();
            if (!alvo.startsWith(raiz) || !Files.exists(alvo)) {
                throw new ResourceNotFoundException("Arquivo não encontrado no storage.");
            }
            return new UrlResource(alvo.toUri());
        } catch (IOException ex) {
            throw new ResourceNotFoundException("Erro ao carregar arquivo: " + ex.getMessage());
        }
    }

    private void criarDiretorio(Path dir) {
        try {
            Files.createDirectories(dir);
        } catch (IOException ex) {
            throw new IllegalStateException("Não foi possível criar diretório de storage: " + dir, ex);
        }
    }

    private String extrairExtensao(String nome) {
        if (nome == null) return "";
        int idx = nome.lastIndexOf('.');
        if (idx < 0 || idx == nome.length() - 1) return "";
        String ext = nome.substring(idx).replaceAll("[^a-zA-Z0-9.]", "");
        return ext.length() <= 10 ? ext.toLowerCase() : "";
    }
}