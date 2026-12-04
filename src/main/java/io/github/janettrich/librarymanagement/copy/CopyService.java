package io.github.janettrich.librarymanagement.copy;

import io.github.janettrich.librarymanagement.exception.ObjectNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CopyService {
    private final CopyRepository copyRepository;

    public CopyService(CopyRepository copyRepository) {
        this.copyRepository = copyRepository;
    }

    @Transactional(readOnly = true)
    public CopyResponse retrieveCopy(long copyId) {
        Copy copy = copyRepository.findById(copyId).orElseThrow(() -> new ObjectNotFoundException("Copy with given id " + copyId + " does not exist"));

        return CopyResponse.fromCopy(copy);
    }

    @Transactional
    public void changeCopyStatus(long copyId, CopyStatusRequest copyRequest) {
        Copy copy = copyRepository.findById(copyId).orElseThrow(() -> new ObjectNotFoundException("Could not find book copy with given id " + copyId));

        copy.setStatus(copyRequest.status());
        copyRepository.save(copy);
    }


}
